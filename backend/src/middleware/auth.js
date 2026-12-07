const jwt = require("jsonwebtoken");
const prisma = require("../lib/prisma");

/**
 * Requires "Authorization: Bearer <token>".
 * Sets req.user = { id, name, email, createdAt } for the logged-in user.
 */
async function authMiddleware(req, res, next) {
  const header = req.headers.authorization || "";
  const [scheme, token] = header.split(" ");

  if (scheme !== "Bearer" || !token) {
    return res.status(401).json({
      success: false,
      message: "Authentication required. Send header: Authorization: Bearer <token>",
    });
  }

  let payload;
  try {
    payload = jwt.verify(token, process.env.JWT_SECRET);
  } catch (err) {
    const message =
      err.name === "TokenExpiredError" ? "Session expired, please log in again" : "Invalid token";
    return res.status(401).json({ success: false, message });
  }

  const user = await prisma.user.findUnique({
    where: { id: Number(payload.sub) },
    select: { id: true, name: true, email: true, createdAt: true },
  });

  if (!user) {
    return res.status(401).json({ success: false, message: "User for this token no longer exists" });
  }

  req.user = user;
  return next();
}

module.exports = authMiddleware;
