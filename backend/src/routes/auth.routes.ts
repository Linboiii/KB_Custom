import { Router } from "express";
import validate from "../middleware/validate";
import authMiddleware from "../middleware/auth";
import { registerSchema, loginSchema } from "../schemas/auth.schema";
import { register, login, me } from "../controllers/auth.controller";

const router = Router();

router.post("/register", validate(registerSchema), register);
router.post("/login", validate(loginSchema), login);
router.get("/me", authMiddleware, me);

export default router;
