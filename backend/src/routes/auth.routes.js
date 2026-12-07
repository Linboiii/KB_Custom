const { Router } = require("express");
const validate = require("../middleware/validate");
const authMiddleware = require("../middleware/auth");
const { registerSchema, loginSchema } = require("../schemas/auth.schema");
const { register, login, me } = require("../controllers/auth.controller");

const router = Router();

router.post("/register", validate(registerSchema), register);
router.post("/login", validate(loginSchema), login);
router.get("/me", authMiddleware, me);

module.exports = router;
