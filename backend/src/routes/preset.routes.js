const { Router } = require("express");
const validate = require("../middleware/validate");
const authMiddleware = require("../middleware/auth");
const {
  createPresetSchema,
  updatePresetSchema,
  presetIdParamSchema,
} = require("../schemas/preset.schema");
const {
  listPresets,
  createPreset,
  updatePreset,
  deletePreset,
} = require("../controllers/preset.controller");

const router = Router();

// Every preset route needs a logged-in user.
router.use(authMiddleware);

router.get("/", listPresets);
router.post("/", validate(createPresetSchema), createPreset);
router.put("/:id", validate(presetIdParamSchema, "params"), validate(updatePresetSchema), updatePreset);
router.delete("/:id", validate(presetIdParamSchema, "params"), deletePreset);

module.exports = router;
