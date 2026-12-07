require("dotenv").config();

if (!process.env.JWT_SECRET) {
  console.error("JWT_SECRET is missing. Copy .env.example to .env first: cp .env.example .env");
  process.exit(1);
}

const app = require("./app");
const prisma = require("./lib/prisma");

const PORT = Number(process.env.PORT) || 3000;

// 0.0.0.0 so the Android emulator (10.0.2.2) and phones on the same Wi-Fi can reach it.
const server = app.listen(PORT, "0.0.0.0", () => {
  console.log(`KeyCraft API listening on http://localhost:${PORT}/api`);
  console.log(`Android emulator base URL: http://10.0.2.2:${PORT}/api/`);
});

async function shutdown() {
  server.close();
  await prisma.$disconnect();
  process.exit(0);
}
process.on("SIGINT", shutdown);
process.on("SIGTERM", shutdown);
