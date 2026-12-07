const { z } = require("zod");

const LAYOUT_TYPES = ["60%", "65%", "75%", "TKL", "100%"];
const RGB_MODES = ["OFF", "SOLID", "BREATHING", "RAINBOW_WAVE", "PULSING"];

const hexColor = (label) =>
  z
    .string({ error: `${label} is required` })
    .trim()
    .regex(/^#([0-9A-Fa-f]{6}|[0-9A-Fa-f]{8})$/, {
      error: `${label} must be a hex color like #RRGGBB or #AARRGGBB`,
    })
    .transform((v) => v.toUpperCase());

/**
 * customKeycapsJson is stored as a string but must contain a JSON object, e.g.
 * {"keys":{"r1_c2":{"color":"#FF2A6D","label":"Q","fnLabel":"F1"}}}
 */
const keycapsJson = z
  .string({ error: "customKeycapsJson must be a JSON string" })
  .max(200_000, { error: "customKeycapsJson is too large" })
  .refine(
    (s) => {
      try {
        const parsed = JSON.parse(s);
        return parsed !== null && typeof parsed === "object" && !Array.isArray(parsed);
      } catch {
        return false;
      }
    },
    { error: "customKeycapsJson must be a valid JSON object string" }
  );

const presetFields = {
  name: z
    .string({ error: "Name is required" })
    .trim()
    .min(1, { error: "Name is required" })
    .max(60, { error: "Name must be at most 60 characters" }),
  layoutType: z.enum(LAYOUT_TYPES, {
    error: `layoutType must be one of: ${LAYOUT_TYPES.join(", ")}`,
  }),
  alphaColor: hexColor("alphaColor"),
  modifierColor: hexColor("modifierColor"),
  accentColor: hexColor("accentColor"),
  caseColor: hexColor("caseColor"),
  rgbMode: z.enum(RGB_MODES, { error: `rgbMode must be one of: ${RGB_MODES.join(", ")}` }),
  rgbBrightness: z
    .number({ error: "rgbBrightness must be a number" })
    .min(0, { error: "rgbBrightness must be between 0 and 1" })
    .max(1, { error: "rgbBrightness must be between 0 and 1" }),
  customKeycapsJson: keycapsJson,
};

/** POST: everything required except customKeycapsJson (defaults to "{}"). */
const createPresetSchema = z.strictObject({
  ...presetFields,
  customKeycapsJson: keycapsJson.default("{}"),
});

/** PUT: any subset of fields, but at least one. */
const updatePresetSchema = z
  .strictObject(presetFields)
  .partial()
  .refine((data) => Object.keys(data).length > 0, {
    error: "Send at least one field to update",
  });

const presetIdParamSchema = z.object({
  id: z.coerce
    .number({ error: "id must be a number" })
    .int({ error: "id must be a whole number" })
    .positive({ error: "id must be a positive number" }),
});

module.exports = {
  LAYOUT_TYPES,
  RGB_MODES,
  createPresetSchema,
  updatePresetSchema,
  presetIdParamSchema,
};
