import { z } from "zod";

export const PART_CATEGORIES = ["PCB", "SWITCH", "KEYCAP", "CASE"] as const;

/** GET /api/parts?category=SWITCH&search=linear  (both optional) */
export const partFilterSchema = z.object({
  category: z
    .string()
    .trim()
    .toUpperCase()
    .pipe(z.enum(PART_CATEGORIES, { error: `category must be one of: ${PART_CATEGORIES.join(", ")}` }))
    .optional(),
  search: z.string().trim().max(60, { error: "search must be at most 60 characters" }).optional(),
});

export const partIdParamSchema = z.object({
  id: z.coerce
    .number({ error: "id must be a number" })
    .int({ error: "id must be a whole number" })
    .positive({ error: "id must be a positive number" }),
});

