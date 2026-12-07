const { z } = require("zod");

const email = z
  .string({ error: "Email is required" })
  .trim()
  .toLowerCase()
  .pipe(z.email({ error: "Invalid email address" }));

const registerSchema = z.strictObject({
  name: z
    .string({ error: "Name is required" })
    .trim()
    .min(2, { error: "Name must be at least 2 characters" })
    .max(60, { error: "Name must be at most 60 characters" }),
  email,
  password: z
    .string({ error: "Password is required" })
    .min(6, { error: "Password must be at least 6 characters" })
    .max(100, { error: "Password must be at most 100 characters" }),
});

const loginSchema = z.strictObject({
  email,
  password: z.string({ error: "Password is required" }).min(1, { error: "Password is required" }),
});

module.exports = { registerSchema, loginSchema };
