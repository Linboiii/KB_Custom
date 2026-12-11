import { Router } from "express";
import validate from "../middleware/validate";
import { partFilterSchema, partIdParamSchema } from "../schemas/part.schema";
import { listParts, getPart } from "../controllers/part.controller";

const router = Router();

// Public: anyone can browse the catalog, no token needed.
router.get("/", validate(partFilterSchema, "query"), listParts);
router.get("/:id", validate(partIdParamSchema, "params"), getPart);

export default router;
