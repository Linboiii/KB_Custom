import { z } from "zod";

const quantity = (min: number) =>
  z
    .number({ error: "quantity must be a number" })
    .int({ error: "quantity must be a whole number" })
    .min(min, { error: `quantity must be at least ${min}` })
    .max(99, { error: "quantity must be at most 99" });

/** POST /api/cart  { partId, quantity? }  — adds to what's already in the cart. */
export const addToCartSchema = z.strictObject({
  partId: z
    .number({ error: "partId is required and must be a number" })
    .int({ error: "partId must be a whole number" })
    .positive({ error: "partId must be a positive number" }),
  quantity: quantity(1).default(1),
});

/** PATCH /api/cart/:itemId  { quantity }  — 0 removes the item. */
export const updateCartSchema = z.strictObject({
  quantity: quantity(0),
});

export const cartItemIdParamSchema = z.object({
  itemId: z.coerce
    .number({ error: "itemId must be a number" })
    .int({ error: "itemId must be a whole number" })
    .positive({ error: "itemId must be a positive number" }),
});

