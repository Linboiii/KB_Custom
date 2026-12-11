import type { Request, Response } from "express";
import bcrypt from "bcryptjs";
import jwt, { type SignOptions } from "jsonwebtoken";
import prisma from "../lib/prisma";
import { HttpError, ok, currentUser } from "../lib/http";
import type { LoginInput, RegisterInput } from "../schemas/auth.schema";

const publicUser = { id: true, name: true, email: true, createdAt: true } as const;

function signToken(user: { id: number; email: string }): string {
  const options: SignOptions = { expiresIn: (process.env.JWT_EXPIRES_IN || "7d") as SignOptions["expiresIn"] };
  return jwt.sign({ sub: String(user.id), email: user.email }, process.env.JWT_SECRET as string, options);
}

export async function register(req: Request, res: Response) {
  const { name, email, password } = req.body as RegisterInput;

  const existing = await prisma.user.findUnique({ where: { email } });
  if (existing) {
    throw new HttpError(409, "Email is already registered", [
      { field: "email", message: "Email is already registered" },
    ]);
  }

  const hashed = await bcrypt.hash(password, 10);
  const user = await prisma.user.create({
    data: { name, email, password: hashed },
    select: publicUser,
  });

  return ok(res, 201, "Registration successful", { user, token: signToken(user) });
}

export async function login(req: Request, res: Response) {
  const { email, password } = req.body as LoginInput;

  const found = await prisma.user.findUnique({ where: { email } });
  const valid = found ? await bcrypt.compare(password, found.password) : false;
  if (!found || !valid) {
    throw new HttpError(401, "Invalid email or password");
  }

  const { password: _omit, ...user } = found;
  return ok(res, 200, "Login successful", { user, token: signToken(user) });
}

export async function me(req: Request, res: Response) {
  const user = currentUser(req);
  const presetCount = await prisma.preset.count({ where: { userId: user.id } });
  return ok(res, 200, "Profile fetched", { user: { ...user, presetCount } });
}
