const bcrypt = require("bcryptjs");
const jwt = require("jsonwebtoken");
const prisma = require("../lib/prisma");
const { HttpError, ok } = require("../lib/http");

const publicUser = { id: true, name: true, email: true, createdAt: true };

function signToken(user) {
  return jwt.sign({ sub: String(user.id), email: user.email }, process.env.JWT_SECRET, {
    expiresIn: process.env.JWT_EXPIRES_IN || "7d",
  });
}

async function register(req, res) {
  const { name, email, password } = req.body;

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

async function login(req, res) {
  const { email, password } = req.body;

  const found = await prisma.user.findUnique({ where: { email } });
  const valid = found ? await bcrypt.compare(password, found.password) : false;
  if (!valid) {
    throw new HttpError(401, "Invalid email or password");
  }

  const { password: _omit, ...user } = found;
  return ok(res, 200, "Login successful", { user, token: signToken(user) });
}

async function me(req, res) {
  const presetCount = await prisma.preset.count({ where: { userId: req.user.id } });
  return ok(res, 200, "Profile fetched", { user: { ...req.user, presetCount } });
}

module.exports = { register, login, me };
