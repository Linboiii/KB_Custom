const express = require("express");
const cors = require("cors");
const authRoutes = require("./routes/auth.routes");
const presetRoutes = require("./routes/preset.routes");
const { notFound, errorHandler } = require("./middleware/error");

const app = express();

app.use(cors());
app.use(express.json({ limit: "1mb" }));

// Simple request log: "POST /api/auth/login 200 12ms"
app.use((req, res, next) => {
  const start = Date.now();
  res.on("finish", () => {
    console.log(`${req.method} ${req.originalUrl} ${res.statusCode} ${Date.now() - start}ms`);
  });
  next();
});

app.get("/api/health", (req, res) => {
  res.json({ success: true, message: "KeyCraft API is running", data: { time: new Date().toISOString() } });
});

app.use("/api/auth", authRoutes);
app.use("/api/presets", presetRoutes);

app.use(notFound);
app.use(errorHandler);

module.exports = app;
