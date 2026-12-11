import type { Request, Response } from "express";
import type { Part } from "@prisma/client";
import crypto from "crypto";
import prisma from "../lib/prisma";
import { HttpError, ok, currentUser } from "../lib/http";
import { withSpecs } from "./part.controller";

const round2 = (n: number) => Math.round(n * 100) / 100;

/** The user's whole cart with part details and totals. */
async function buildCart(userId: number) {
  const rows = await prisma.cartItem.findMany({
    where: { userId },
    include: { part: true },
    orderBy: { id: "asc" },
  });
  const items = rows.map((row) => ({
    id: row.id,
    partId: row.partId,
    quantity: row.quantity,
    lineTotal: round2(row.part.price * row.quantity),
    part: withSpecs(row.part),
  }));
  return {
    items,
    itemsCount: items.reduce((sum, i) => sum + i.quantity, 0),
    totalPrice: round2(items.reduce((sum, i) => sum + i.lineTotal, 0)),
  };
}

/** Loads a cart item and makes sure it belongs to the logged-in user. */
async function findOwnedItem(itemId: number, userId: number) {
  const item = await prisma.cartItem.findUnique({ where: { id: itemId }, include: { part: true } });
  if (!item) throw new HttpError(404, `Cart item ${itemId} not found`);
  if (item.userId !== userId) throw new HttpError(403, "You do not have access to this cart item");
  return item;
}

function checkStock(part: Part, quantity: number) {
  if (quantity > part.stock) {
    throw new HttpError(409, `Only ${part.stock} of "${part.name}" left in stock`);
  }
}

export async function getCart(req: Request, res: Response) {
  const cart = await buildCart(currentUser(req).id);
  return ok(res, 200, `Cart has ${cart.itemsCount} item(s)`, cart);
}

export async function addToCart(req: Request, res: Response) {
  const userId = currentUser(req).id;
  const { partId, quantity } = req.body as { partId: number; quantity: number };
  const part = await prisma.part.findUnique({ where: { id: partId } });
  if (!part) throw new HttpError(404, `Part ${partId} not found`);

  const existing = await prisma.cartItem.findUnique({
    where: { userId_partId: { userId, partId } },
  });
  const newQuantity = (existing?.quantity ?? 0) + quantity;
  if (newQuantity > 99) throw new HttpError(400, "You can have at most 99 of one part in the cart");
  checkStock(part, newQuantity);

  await prisma.cartItem.upsert({
    where: { userId_partId: { userId, partId } },
    create: { userId, partId, quantity },
    update: { quantity: newQuantity },
  });
  return ok(res, existing ? 200 : 201, `Added ${quantity} × ${part.name}`, await buildCart(userId));
}

export async function updateCartItem(req: Request, res: Response) {
  const userId = currentUser(req).id;
  const itemId: number = req.validatedParams.itemId;
  const { quantity } = req.body as { quantity: number };
  const item = await findOwnedItem(itemId, userId);

  if (quantity === 0) {
    await prisma.cartItem.delete({ where: { id: itemId } });
    return ok(res, 200, `Removed ${item.part.name}`, await buildCart(userId));
  }
  checkStock(item.part, quantity);
  await prisma.cartItem.update({ where: { id: itemId }, data: { quantity } });
  return ok(res, 200, "Quantity updated", await buildCart(userId));
}

export async function removeCartItem(req: Request, res: Response) {
  const userId = currentUser(req).id;
  const itemId: number = req.validatedParams.itemId;
  const item = await findOwnedItem(itemId, userId);
  await prisma.cartItem.delete({ where: { id: itemId } });
  return ok(res, 200, `Removed ${item.part.name}`, await buildCart(userId));
}

/**
 * Simulated checkout: no payment. Checks stock, lowers it, empties the cart
 * and returns a receipt. Runs in one transaction so it's all-or-nothing.
 */
export async function checkout(req: Request, res: Response) {
  const userId = currentUser(req).id;
  const cart = await buildCart(userId);
  if (cart.items.length === 0) throw new HttpError(400, "Your cart is empty");

  await prisma.$transaction(async (tx) => {
    for (const item of cart.items) {
      const part = await tx.part.findUnique({ where: { id: item.partId } });
      if (!part) throw new HttpError(404, `Part ${item.partId} not found`);
      checkStock(part, item.quantity);
      await tx.part.update({ where: { id: item.partId }, data: { stock: { decrement: item.quantity } } });
    }
    await tx.cartItem.deleteMany({ where: { userId } });
  });

  const receipt = {
    orderId: `KC-${crypto.randomBytes(4).toString("hex").toUpperCase()}`,
    itemsCount: cart.itemsCount,
    totalPaid: cart.totalPrice,
    timestamp: new Date().toISOString(),
    items: cart.items.map((i) => ({ name: i.part.name, quantity: i.quantity, lineTotal: i.lineTotal })),
  };
  return ok(res, 201, "Order placed", receipt);
}
