const prisma = require("../lib/prisma");
const { HttpError, ok } = require("../lib/http");

/** Loads a preset and makes sure it belongs to the logged-in user. */
async function findOwnedPreset(id, userId) {
  const preset = await prisma.preset.findUnique({ where: { id } });
  if (!preset) {
    throw new HttpError(404, `Preset ${id} not found`);
  }
  if (preset.userId !== userId) {
    throw new HttpError(403, "You do not have access to this preset");
  }
  return preset;
}

async function listPresets(req, res) {
  const presets = await prisma.preset.findMany({
    where: { userId: req.user.id },
    orderBy: { updatedAt: "desc" },
  });
  return ok(res, 200, `Found ${presets.length} preset(s)`, presets);
}

async function createPreset(req, res) {
  const preset = await prisma.preset.create({
    data: { ...req.body, userId: req.user.id },
  });
  return ok(res, 201, "Preset saved", preset);
}

async function updatePreset(req, res) {
  const { id } = req.validatedParams;
  await findOwnedPreset(id, req.user.id);

  const preset = await prisma.preset.update({
    where: { id },
    data: req.body,
  });
  return ok(res, 200, "Preset updated", preset);
}

async function deletePreset(req, res) {
  const { id } = req.validatedParams;
  await findOwnedPreset(id, req.user.id);

  await prisma.preset.delete({ where: { id } });
  return ok(res, 200, "Preset deleted", { id });
}

module.exports = { listPresets, createPreset, updatePreset, deletePreset };
