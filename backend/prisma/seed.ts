// Fills the database with a demo account and the parts catalog.
// Safe to run more than once: it only adds what's missing.
//
//   npm run db:seed      (or: npx tsx prisma/seed.ts)

import "dotenv/config";
import bcrypt from "bcryptjs";
import { PrismaClient, type Prisma } from "@prisma/client";

const prisma = new PrismaClient();

const DEMO = { name: "Billy", email: "billy@test.com", password: "password123" };

const STARTER_PRESET = {
  name: "Cyberpunk 75% Starter",
  layoutType: "75%",
  alphaColor: "#1B1B2F",
  modifierColor: "#3A2A5C",
  accentColor: "#FF2A6D",
  caseColor: "#1A1A22",
  rgbMode: "RAINBOW_WAVE",
  rgbBrightness: 0.8,
  customKeycapsJson: JSON.stringify({ version: 1, rgbColor: "#05D9E8", caseMaterial: "ANODIZED", rgbSpeed: 1, keys: {} }),
  switchType: "Linear",
  switchHousing: "Polycarbonate",
  switchStem: "POM",
  springWeight: 55,
  isLubed: true,
  isFilmed: false,
};

const specs = (o: Record<string, unknown>) => JSON.stringify(o);

const PARTS: Prisma.PartCreateInput[] = [
  // ---- PCB
  { name: "Aurora 65 Hot-swap PCB", brand: "KeyCraft Labs", category: "PCB", price: 54.0, stock: 40, badge: "BEST SELLER",
    description: "65% hot-swap PCB with south-facing sockets, per-key RGB and USB-C. Works with VIA.",
    specsJson: specs({ layout: "65%", hotswap: true, rgb: "Per-key", firmware: "QMK / VIA", connector: "USB-C" }), accentHex: "#5CE1FF" },
  { name: "Tempest 75 Tri-mode PCB", brand: "Nimbus", category: "PCB", price: 79.0, stock: 22, badge: "NEW",
    description: "75% PCB with wired, 2.4 GHz and Bluetooth modes. Rotary encoder support.",
    specsJson: specs({ layout: "75%", hotswap: true, rgb: "Per-key", wireless: "2.4G + BT 5.1", encoder: true }), accentHex: "#8E44FF" },
  { name: "Solder 60 Classic PCB", brand: "Vintage Works", category: "PCB", price: 32.0, stock: 65, badge: null,
    description: "Solder-only 60% PCB with split backspace and split right shift options.",
    specsJson: specs({ layout: "60%", hotswap: false, rgb: "None", firmware: "QMK" }), accentHex: "#00FF9C" },
  { name: "Titan TKL Hot-swap PCB", brand: "Nimbus", category: "PCB", price: 68.0, stock: 18, badge: null,
    description: "Tenkeyless hot-swap PCB with flex cuts for a softer typing feel.",
    specsJson: specs({ layout: "TKL", hotswap: true, rgb: "Underglow", flexCuts: true }), accentHex: "#FFB547" },

  // ---- SWITCH (price per pack of 10)
  { name: "Nebula Linear (x10)", brand: "Gateron", category: "SWITCH", price: 6.5, stock: 300, badge: "BEST SELLER",
    description: "Smooth, factory-lubed linear switch. 45 g actuation, nylon housing.",
    specsJson: specs({ type: "Linear", actuation: "45g", travel: "4.0mm", housing: "Nylon", stem: "POM", lubed: true }), accentHex: "#FF4FA3" },
  { name: "Thock Tactile (x10)", brand: "Akko", category: "SWITCH", price: 7.0, stock: 250, badge: null,
    description: "Rounded tactile bump with a deep, muted sound. 62 g bottom-out.",
    specsJson: specs({ type: "Tactile", actuation: "55g", travel: "3.8mm", housing: "POM", stem: "UHMWPE", lubed: true }), accentHex: "#FFB547" },
  { name: "Crisp Clicky (x10)", brand: "Kailh", category: "SWITCH", price: 5.5, stock: 400, badge: null,
    description: "Click-bar switch with a sharp, loud click. Classic typing feel.",
    specsJson: specs({ type: "Clicky", actuation: "50g", travel: "3.6mm", housing: "Polycarbonate", stem: "POM", lubed: false }), accentHex: "#5CE1FF" },
  { name: "Silk Silent Linear (x10)", brand: "Gateron", category: "SWITCH", price: 8.0, stock: 120, badge: "NEW",
    description: "Dampened linear switch for quiet offices. Soft bottom-out and top-out.",
    specsJson: specs({ type: "Linear", actuation: "40g", travel: "3.5mm", housing: "Nylon", stem: "LY", lubed: true, silent: true }), accentHex: "#9AA4B4" },

  // ---- KEYCAP
  { name: "Cyberpunk PBT Keycap Set", brand: "KeyCraft Labs", category: "KEYCAP", price: 49.0, stock: 35, badge: "BEST SELLER",
    description: "Dye-sub PBT, Cherry profile, 140 keys. Neon pink accents on a deep purple base.",
    specsJson: specs({ material: "PBT", profile: "Cherry", legends: "Dye-sub", keys: 140 }), accentHex: "#FF2A6D" },
  { name: "Botanical Doubleshot Set", brand: "Domikey", category: "KEYCAP", price: 69.0, stock: 20, badge: null,
    description: "Doubleshot ABS keycaps in forest greens and cream. Sharp, never-fading legends.",
    specsJson: specs({ material: "ABS", profile: "Cherry", legends: "Doubleshot", keys: 129 }), accentHex: "#3A5A40" },
  { name: "Retro 9009 Keycap Set", brand: "Vintage Works", category: "KEYCAP", price: 59.0, stock: 28, badge: null,
    description: "Retro beige and grey with red accents, inspired by old office keyboards.",
    specsJson: specs({ material: "PBT", profile: "OEM", legends: "Dye-sub", keys: 135 }), accentHex: "#B5463A" },
  { name: "Arctic Low-profile Set", brand: "Akko", category: "KEYCAP", price: 39.0, stock: 50, badge: "NEW",
    description: "White and ice-blue low-profile keycaps with shine-through legends for RGB.",
    specsJson: specs({ material: "PBT", profile: "Low-profile", legends: "Shine-through", keys: 120 }), accentHex: "#2D7BFF" },

  // ---- CASE
  { name: "Monolith 65 Aluminum Case", brand: "KeyCraft Labs", category: "CASE", price: 129.0, stock: 12, badge: "BEST SELLER",
    description: "CNC 6063 aluminum, anodized finish, gasket mount. Weighs 1.6 kg.",
    specsJson: specs({ layout: "65%", material: "Aluminum 6063", mount: "Gasket", typingAngle: "7°", weight: "1.6kg" }), accentHex: "#1A1A22" },
  { name: "Prism 75 Polycarbonate Case", brand: "Nimbus", category: "CASE", price: 89.0, stock: 25, badge: null,
    description: "Frosted polycarbonate case that glows with underglow RGB. Tray mount.",
    specsJson: specs({ layout: "75%", material: "Polycarbonate", mount: "Tray", typingAngle: "6°" }), accentHex: "#E9EDF3" },
  { name: "Walnut 60 Wood Case", brand: "Vintage Works", category: "CASE", price: 74.0, stock: 15, badge: null,
    description: "Solid walnut case with an oil finish. Warm, deep sound.",
    specsJson: specs({ layout: "60%", material: "Walnut", mount: "Tray", typingAngle: "6°" }), accentHex: "#6B4226" },
  { name: "Vanguard TKL Steel Case", brand: "Nimbus", category: "CASE", price: 149.0, stock: 8, badge: "NEW",
    description: "Heavy stainless steel bottom with an aluminum top. Top mount, very solid.",
    specsJson: specs({ layout: "TKL", material: "Steel + Aluminum", mount: "Top", typingAngle: "8°", weight: "2.4kg" }), accentHex: "#FFB547" },
];

async function main() {
  // Demo user
  let user = await prisma.user.findUnique({ where: { email: DEMO.email } });
  if (!user) {
    user = await prisma.user.create({
      data: { name: DEMO.name, email: DEMO.email, password: await bcrypt.hash(DEMO.password, 10) },
    });
    console.log(`Created demo user ${DEMO.email} / ${DEMO.password}`);
  } else {
    console.log(`Demo user ${DEMO.email} already exists`);
  }

  // Starter preset
  const hasStarter = await prisma.preset.findFirst({ where: { userId: user.id, name: STARTER_PRESET.name } });
  if (!hasStarter) {
    await prisma.preset.create({ data: { ...STARTER_PRESET, userId: user.id } });
    console.log(`Created preset "${STARTER_PRESET.name}"`);
  }

  // Parts (matched by name so running again doesn't duplicate them)
  let added = 0;
  for (const part of PARTS) {
    const exists = await prisma.part.findFirst({ where: { name: part.name } });
    if (!exists) {
      await prisma.part.create({ data: part });
      added++;
    }
  }
  const total = await prisma.part.count();
  console.log(`Parts: added ${added}, ${total} in catalog`);
}

main()
  .catch((err) => {
    console.error(err);
    process.exitCode = 1;
  })
  .finally(() => prisma.$disconnect());
