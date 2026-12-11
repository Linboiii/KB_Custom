-- CreateTable
CREATE TABLE "Part" (
    "id" INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT,
    "name" TEXT NOT NULL,
    "brand" TEXT NOT NULL,
    "category" TEXT NOT NULL,
    "price" REAL NOT NULL,
    "stock" INTEGER NOT NULL,
    "badge" TEXT,
    "description" TEXT NOT NULL,
    "specsJson" TEXT NOT NULL,
    "accentHex" TEXT NOT NULL
);

-- CreateTable
CREATE TABLE "CartItem" (
    "id" INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT,
    "userId" INTEGER NOT NULL,
    "partId" INTEGER NOT NULL,
    "quantity" INTEGER NOT NULL DEFAULT 1,
    CONSTRAINT "CartItem_userId_fkey" FOREIGN KEY ("userId") REFERENCES "User" ("id") ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT "CartItem_partId_fkey" FOREIGN KEY ("partId") REFERENCES "Part" ("id") ON DELETE CASCADE ON UPDATE CASCADE
);

-- RedefineTables
PRAGMA defer_foreign_keys=ON;
PRAGMA foreign_keys=OFF;
CREATE TABLE "new_Preset" (
    "id" INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT,
    "userId" INTEGER NOT NULL,
    "name" TEXT NOT NULL,
    "layoutType" TEXT NOT NULL,
    "alphaColor" TEXT NOT NULL,
    "modifierColor" TEXT NOT NULL,
    "accentColor" TEXT NOT NULL,
    "caseColor" TEXT NOT NULL,
    "rgbMode" TEXT NOT NULL,
    "rgbBrightness" REAL NOT NULL,
    "customKeycapsJson" TEXT NOT NULL,
    "switchType" TEXT NOT NULL DEFAULT 'Linear',
    "switchHousing" TEXT NOT NULL DEFAULT 'Polycarbonate',
    "switchStem" TEXT NOT NULL DEFAULT 'POM',
    "springWeight" INTEGER NOT NULL DEFAULT 55,
    "isLubed" BOOLEAN NOT NULL DEFAULT true,
    "isFilmed" BOOLEAN NOT NULL DEFAULT false,
    "createdAt" DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    "updatedAt" DATETIME NOT NULL,
    CONSTRAINT "Preset_userId_fkey" FOREIGN KEY ("userId") REFERENCES "User" ("id") ON DELETE CASCADE ON UPDATE CASCADE
);
INSERT INTO "new_Preset" ("accentColor", "alphaColor", "caseColor", "createdAt", "customKeycapsJson", "id", "layoutType", "modifierColor", "name", "rgbBrightness", "rgbMode", "updatedAt", "userId") SELECT "accentColor", "alphaColor", "caseColor", "createdAt", "customKeycapsJson", "id", "layoutType", "modifierColor", "name", "rgbBrightness", "rgbMode", "updatedAt", "userId" FROM "Preset";
DROP TABLE "Preset";
ALTER TABLE "new_Preset" RENAME TO "Preset";
CREATE INDEX "Preset_userId_idx" ON "Preset"("userId");
PRAGMA foreign_keys=ON;
PRAGMA defer_foreign_keys=OFF;

-- CreateIndex
CREATE INDEX "Part_category_idx" ON "Part"("category");

-- CreateIndex
CREATE UNIQUE INDEX "CartItem_userId_partId_key" ON "CartItem"("userId", "partId");
