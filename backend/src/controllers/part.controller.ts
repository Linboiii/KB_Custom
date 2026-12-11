import type { Request, Response } from "express";
import type { Part, Prisma } from "@prisma/client";
import prisma from "../lib/prisma";
import { HttpError, ok } from "../lib/http";

/** Adds a parsed `specs` object next to the stored specsJson string. */
export function withSpecs(part: Part) {
  let specs: Record<string, unknown> = {};
  try {
    specs = JSON.parse(part.specsJson);
  } catch {
    specs = {};
  }
  return { ...part, specs };
}

export async function listParts(req: Request, res: Response) {
  const { category, search } = req.validatedQuery as { category?: string; search?: string };
  const where: Prisma.PartWhereInput = {};
  if (category) where.category = category;
  if (search) {
    // SQLite "contains" is already case-insensitive for plain ASCII text
    where.OR = [
      { name: { contains: search } },
      { brand: { contains: search } },
      { description: { contains: search } },
    ];
  }

  const parts = await prisma.part.findMany({ where, orderBy: [{ category: "asc" }, { price: "asc" }] });
  return ok(res, 200, `Found ${parts.length} part(s)`, parts.map(withSpecs));
}

export async function getPart(req: Request, res: Response) {
  const id: number = req.validatedParams.id;
  const part = await prisma.part.findUnique({ where: { id } });
  if (!part) throw new HttpError(404, `Part ${id} not found`);
  return ok(res, 200, "Part found", withSpecs(part));
}
