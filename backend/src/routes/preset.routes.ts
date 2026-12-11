import { Router } from "express";
import validate from "../middleware/validate";
import authMiddleware from "../middleware/auth";
import {
  createPresetSchema,
  updatePresetSchema,
  presetIdParamSchema,
} from "../schemas/preset.schema";
import {
  listPresets,
  getPreset,
  createPreset,
  updatePreset,
  deletePreset,
} from "../controllers/preset.controller";

const router = Router();

// Every preset route needs a logged-in user.
router.use(authMiddleware);

router.get("/", listPresets);
router.get("/:id", validate(presetIdParamSchema, "params"), getPreset);
router.post("/", validate(createPresetSchema), createPreset);
router.put("/:id", validate(presetIdParamSchema, "params"), validate(updatePresetSchema), updatePreset);
router.delete("/:id", validate(presetIdParamSchema, "params"), deletePreset);

export default router;
