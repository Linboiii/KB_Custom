/**
 * Reusable Zod validation middleware.
 *
 *   router.post("/", validate(createPresetSchema), handler)            // validates req.body
 *   router.put("/:id", validate(idParamSchema, "params"), handler)     // validates req.params
 *
 * On success the parsed (trimmed / coerced / stripped) data replaces req.body,
 * or is stored on req.validatedParams for params.
 * On failure it responds 400:
 *   { success: false, message: "Validation error",
 *     errors: [{ field: "email", message: "Invalid email address" }, ...] }
 */
function validate(schema, source = "body") {
  return (req, res, next) => {
    const input = source === "params" ? req.params : req.body ?? {};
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
    } else {
      req.body = result.data;
    }
    return next();
  };
}

module.exports = validate;
