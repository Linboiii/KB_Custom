import { PrismaClient } from "@prisma/client";

// One shared client for the whole process.
const prisma = new PrismaClient();

export default prisma;
