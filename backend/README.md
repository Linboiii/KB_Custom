# KeyCraft API

REST API for the KeyCraft keyboard configurator app (`../keyConfig`).
Node.js + Express 5 + Zod 4 + Prisma 6 (SQLite) + JWT.

## Setup

Needs Node.js 18 or newer.

```bash
cd backend
npm install
cp .env.example .env
npx prisma migrate dev --name init
npm start
```

The API runs at `http://localhost:3000/api`. The Android emulator reaches it at `http://10.0.2.2:3000/api/`.

If you see `@prisma/client did not initialize yet`, run `npx prisma generate` (newer npm versions can skip Prisma's install script).

Other commands:

| Command | What it does |
| --- | --- |
| `npm run dev` | Start with auto-restart on file changes |
| `npm run smoke` | Test all endpoints against the running server (22 checks) |
| `npx prisma studio` | Browse the database in your browser |

## Endpoints

| Method | Path | Auth | Body |
| --- | --- | --- | --- |
| POST | `/api/auth/register` | – | `name`, `email`, `password` (min 6) |
| POST | `/api/auth/login` | – | `email`, `password` |
| GET | `/api/auth/me` | Bearer | – |
| GET | `/api/presets` | Bearer | – |
| POST | `/api/presets` | Bearer | preset fields |
| PUT | `/api/presets/:id` | Bearer | any preset fields (at least one) |
| DELETE | `/api/presets/:id` | Bearer | – |

Preset fields:

| Field | Rule |
| --- | --- |
| `name` | 1–60 chars |
| `layoutType` | `60%`, `65%`, `75%`, `TKL`, `100%` |
| `alphaColor`, `modifierColor`, `accentColor`, `caseColor` | `#RRGGBB` or `#AARRGGBB` |
| `rgbMode` | `OFF`, `SOLID`, `BREATHING`, `RAINBOW_WAVE`, `PULSING` |
| `rgbBrightness` | number 0–1 |
| `customKeycapsJson` | JSON object as a string, optional (default `"{}"`) |

The Android app stores the RGB light color, per-key paint and remapped legends in `customKeycapsJson`. Key ids are `r<row>c<column>` in the chosen layout:

```json
{"version": 1, "rgbColor": "#05D9E8", "keys": {"r1c1": {"color": "#F1C40F", "label": "Q", "fnLabel": "Esc"}}}
```

## Responses

Success:

```json
{ "success": true, "message": "Login successful", "data": { "user": { ... }, "token": "..." } }
```

Validation error (400):

```json
{
  "success": false,
  "message": "Validation error",
  "errors": [
    { "field": "email", "message": "Invalid email address" },
    { "field": "password", "message": "Password must be at least 6 characters" }
  ]
}
```

Other errors: `401` (no/invalid token, wrong login), `403` (preset belongs to another user), `404` (not found), `409` (email already registered).

## Postman

Import `KeyCraft_Postman_Collection.json`. Run **Register** or **Login** first: the test script saves the token, and every protected request uses it automatically. **Create Preset** saves `preset_id` for Update and Delete.

## Switching to MySQL

1. In `prisma/schema.prisma` change `provider = "sqlite"` to `provider = "mysql"`.
2. In `.env` set `DATABASE_URL="mysql://USER:PASSWORD@localhost:3306/keycraft"`.
3. Delete `prisma/migrations/`, then run `npx prisma migrate dev --name init`.

## Project layout

```
src/
  server.js              starts the server
  app.js                 Express app, routes, error handling
  lib/prisma.js          shared Prisma client
  lib/http.js            HttpError + success helper
  middleware/validate.js validate(schema) — Zod safeParse → 400
  middleware/auth.js     Bearer JWT check → req.user
  middleware/error.js    404 + error → JSON
  schemas/               Zod schemas
  controllers/           route handlers
  routes/                routers
prisma/schema.prisma     User + Preset models
scripts/smoke-test.js    end-to-end check
```
