import type { Request, Response, NextFunction } from "express";
import type { ZodType } from "zod";

type Source = "body" | "params" | "query";

/**
 * Reusable Zod validation middleware.
 *
 *   router.post("/", validate(createPresetSchema), handler)            // validates req.body
 *   router.put("/:id", validate(idParamSchema, "params"), handler)     // validates req.params
 *   router.get("/", validate(filterSchema, "query"), handler)          // validates req.query
 *
 * On success the parsed (trimmed / coerced / stripped) data replaces req.body,
 * or is stored on req.validatedParams / req.validatedQuery for params / query.
 * On failure it responds 400:
 *   { success: false, message: "Validation error",
 *     errors: [{ field: "email", message: "Invalid email address" }, ...] }
 */
export default function validate(schema: ZodType, source: Source = "body") {
  return (req: Request, res: Response, next: NextFunction) => {
    const input = source === "params" ? req.params : source === "query" ? req.query : req.body ?? {};
    const result = schema.safeParse(input);

    if (!result.success) {
      return res.status(400).json({
        success: false,
        message: "Validation error",
        errors: result.error.issues.map((issue) => ({
          field: issue.path.length ? issue.path.join(".") : source,
          message: issue.message,
        })),
      });
    }

    if (source === "params") {
      req.validatedParams = result.data;
    } else if (source === "query") {
      // req.query can't be reassigned in Express 5, so keep the parsed copy here
      req.validatedQuery = result.data;
    } else {
      req.body = result.data;
    }
    return next();
  };
}
