import { z } from "zod";

export const LAYOUT_TYPES = ["60%", "65%", "75%", "TKL", "100%"] as const;
export const RGB_MODES = ["OFF", "SOLID", "BREATHING", "RAINBOW_WAVE", "PULSING"] as const;
export const SWITCH_TYPES = ["Linear", "Tactile", "Clicky"] as const;
export const SWITCH_HOUSINGS = ["Polycarbonate", "Nylon", "POM", "UHMWPE"] as const;
export const SWITCH_STEMS = ["POM", "Nylon", "UHMWPE", "LY"] as const;

const hexColor = (label: string) =>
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

  // Switch Lab
  switchType: z.enum(SWITCH_TYPES, { error: `switchType must be one of: ${SWITCH_TYPES.join(", ")}` }),
  switchHousing: z.enum(SWITCH_HOUSINGS, {
    error: `switchHousing must be one of: ${SWITCH_HOUSINGS.join(", ")}`,
  }),
  switchStem: z.enum(SWITCH_STEMS, { error: `switchStem must be one of: ${SWITCH_STEMS.join(", ")}` }),
  springWeight: z
    .number({ error: "springWeight must be a number" })
    .int({ error: "springWeight must be a whole number of grams" })
    .min(35, { error: "springWeight must be between 35 and 80 grams" })
    .max(80, { error: "springWeight must be between 35 and 80 grams" }),
  isLubed: z.boolean({ error: "isLubed must be true or false" }),
  isFilmed: z.boolean({ error: "isFilmed must be true or false" }),
};

/**
 * POST: looks + RGB are required. customKeycapsJson defaults to "{}" and the
 * Switch Lab fields default to a lubed 55 g linear switch.
 */
export const createPresetSchema = z.strictObject({
  ...presetFields,
  customKeycapsJson: keycapsJson.default("{}"),
  switchType: presetFields.switchType.default("Linear"),
  switchHousing: presetFields.switchHousing.default("Polycarbonate"),
  switchStem: presetFields.switchStem.default("POM"),
  springWeight: presetFields.springWeight.default(55),
  isLubed: presetFields.isLubed.default(true),
  isFilmed: presetFields.isFilmed.default(false),
});

/** PUT: any subset of fields, but at least one. */
export const updatePresetSchema = z
  .strictObject(presetFields)
  .partial()
  .refine((data) => Object.keys(data).length > 0, {
    error: "Send at least one field to update",
  });

export const presetIdParamSchema = z.object({
  id: z.coerce
    .number({ error: "id must be a number" })
    .int({ error: "id must be a whole number" })
    .positive({ error: "id must be a positive number" }),
});

export type CreatePresetInput = z.infer<typeof createPresetSchema>;
export type UpdatePresetInput = z.infer<typeof updatePresetSchema>;
