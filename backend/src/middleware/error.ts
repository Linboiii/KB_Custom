import type { Request, Response, NextFunction } from "express";
import { HttpError } from "../lib/http";

export function notFound(req: Request, res: Response) {
  res.status(404).json({ success: false, message: `Route not found: ${req.method} ${req.originalUrl}` });
}

// Express knows this is the error handler because it has 4 parameters.
// eslint-disable-next-line @typescript-eslint/no-unused-vars
export function errorHandler(err: any, req: Request, res: Response, next: NextFunction) {
  // Malformed JSON body from express.json()
  if (err?.type === "entity.parse.failed") {
    return res.status(400).json({
      success: false,
      message: "Validation error",
      errors: [{ field: "body", message: "Request body is not valid JSON" }],
    });
  }

  if (err instanceof HttpError) {
    const body: Record<string, unknown> = { success: false, message: err.message };
    if (err.errors) body.errors = err.errors;
    return res.status(err.status).json(body);
  }

  // Prisma unique constraint (e.g. race on duplicate email)
  if (err?.code === "P2002") {
    return res.status(409).json({ success: false, message: "A record with this value already exists" });
  }
  // Prisma record not found
  if (err?.code === "P2025") {
    return res.status(404).json({ success: false, message: "Record not found" });
  }

  console.error(err);
  return res.status(500).json({ success: false, message: "Internal server error" });
}
