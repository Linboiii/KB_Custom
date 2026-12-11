import type { Response } from "express";

export interface FieldError {
  field: string;
  message: string;
}

/** Error with an HTTP status, thrown from controllers and turned into JSON by errorHandler. */
export class HttpError extends Error {
  status: number;
  errors?: FieldError[];

  constructor(status: number, message: string, errors?: FieldError[]) {
    super(message);
    this.status = status;
    this.errors = errors;
  }
}

/** Consistent success envelope: { success: true, message, data }. */
export function ok<T>(res: Response, status: number, message: string, data: T) {
  return res.status(status).json({ success: true, message, data });
}

/** The logged-in user. Only call this after authMiddleware has run. */
export function currentUser(req: { user?: import("../types/express").AuthUser }) {
  if (!req.user) throw new HttpError(401, "Authentication required");
  return req.user;
}
