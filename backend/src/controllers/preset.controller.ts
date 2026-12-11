import type { Request, Response } from "express";
import prisma from "../lib/prisma";
import { HttpError, ok, currentUser } from "../lib/http";
import type { CreatePresetInput, UpdatePresetInput } from "../schemas/preset.schema";

/** Loads a preset and makes sure it belongs to the logged-in user. */
async function findOwnedPreset(id: number, userId: number) {
  const preset = await prisma.preset.findUnique({ where: { id } });
  if (!preset) {
    throw new HttpError(404, `Preset ${id} not found`);
  }
  if (preset.userId !== userId) {
    throw new HttpError(403, "You do not have access to this preset");
  }
  return preset;
}

export async function listPresets(req: Request, res: Response) {
  const presets = await prisma.preset.findMany({
    where: { userId: currentUser(req).id },
    orderBy: { updatedAt: "desc" },
  });
  return ok(res, 200, `Found ${presets.length} preset(s)`, presets);
}

export async function getPreset(req: Request, res: Response) {
  const preset = await findOwnedPreset(req.validatedParams.id, currentUser(req).id);
  return ok(res, 200, "Preset found", preset);
}

export async function createPreset(req: Request, res: Response) {
  const body = req.body as CreatePresetInput;
  const preset = await prisma.preset.create({
    data: { ...body, userId: currentUser(req).id },
  });
  return ok(res, 201, "Preset saved", preset);
}

export async function updatePreset(req: Request, res: Response) {
  const id: number = req.validatedParams.id;
  await findOwnedPreset(id, currentUser(req).id);

  const preset = await prisma.preset.update({
    where: { id },
    data: req.body as UpdatePresetInput,
  });
  return ok(res, 200, "Preset updated", preset);
}

export async function deletePreset(req: Request, res: Response) {
  const id: number = req.validatedParams.id;
  await findOwnedPreset(id, currentUser(req).id);

  await prisma.preset.delete({ where: { id } });
  return ok(res, 200, "Preset deleted", { id });
}
