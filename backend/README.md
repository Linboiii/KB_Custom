# KeyCraft API

This is the backend for my KeyCraft app. It handles user accounts and saving keyboard presets.

Built with Node.js + Express, Zod (validation), Prisma (database, using SQLite) and JWT (login tokens).

## Setup

You need Node.js 18 or newer.

```bash
cd backend
npm install
cp .env.example .env
npx prisma migrate dev --name init
npm start
```

The server runs on `http://localhost:3000/api`. I used SQLite so you don't have to install a database, it just makes a `dev.db` file.

If you get the error `@prisma/client did not initialize yet`, run `npx prisma generate` and start again.

Other commands I use:

- `npm run dev` restarts the server automatically when I change a file
- `npm run smoke` tests all the endpoints against the running server
- `npx prisma studio` opens the database in the browser so you can see the data

## Endpoints

Auth:

- `POST /api/auth/register` makes a new account. Needs `name`, `email`, `password` (at least 6 characters)
- `POST /api/auth/login` logs in with `email` and `password`, and gives back a token
- `GET /api/auth/me` returns the logged in user (needs token)

Presets (all need a token):

- `GET /api/presets` gets all your presets. You only get your own, not other people's
- `POST /api/presets` saves a new preset
- `PUT /api/presets/:id` updates a preset. You can send just the fields you want to change
- `DELETE /api/presets/:id` deletes a preset

For the protected ones, send the token in the header like this: `Authorization: Bearer <token>`.

### Preset fields

- `name`: 1 to 60 characters
- `layoutType`: `60%`, `65%`, `75%`, `TKL` or `100%`
- `alphaColor`, `modifierColor`, `accentColor`, `caseColor`: hex colors like `#FF2A6D`
- `rgbMode`: `OFF`, `SOLID`, `BREATHING`, `RAINBOW_WAVE` or `PULSING`
- `rgbBrightness`: number from 0 to 1
- `customKeycapsJson`: optional, a JSON string. The app puts extra stuff here like the RGB color, the case material and per-key colors/labels

Example of `customKeycapsJson`:

```json
{"version": 1, "rgbColor": "#05D9E8", "caseMaterial": "ANODIZED", "keys": {"r1c1": {"color": "#F1C40F", "label": "Q", "fnLabel": "Esc"}}}
```

Key ids are `r<row>c<column>`, so `r1c1` is row 1, column 1.

## Responses

Every response has the same shape so the app can handle them the same way.

When it works:

```json
{ "success": true, "message": "Login successful", "data": { "user": { ... }, "token": "..." } }
```

When validation fails (400), it tells you which fields are wrong:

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

Other errors:

- `401` no token, bad token, or wrong password
- `403` you tried to change a preset that isn't yours
- `404` preset not found
- `409` email is already registered

## Testing with Postman

Import `KeyCraft_Postman_Collection.json` into Postman. It has all the endpoints plus some error cases.

The easiest way is to click the collection and press **Run**, it goes through everything in order and every request has tests. You can also send them one by one. Login saves the token automatically, so you don't have to copy paste it. Create Preset also saves the new id for Update and Delete.

Demo account: `billy@test.com` / `password123`

## Using MySQL instead

1. In `prisma/schema.prisma` change `provider = "sqlite"` to `provider = "mysql"`
2. In `.env` change `DATABASE_URL` to `"mysql://USER:PASSWORD@localhost:3306/keycraft"`
3. Delete the `prisma/migrations` folder and run `npx prisma migrate dev --name init` again

## Folder structure

```
src/
  server.js              starts the server
  app.js                 sets up express and the routes
  lib/                   prisma client + small helpers
  middleware/validate.js checks the request body with a Zod schema
  middleware/auth.js     checks the JWT token
  middleware/error.js    turns errors into JSON responses
  schemas/               the Zod schemas
  controllers/           the actual logic for each route
  routes/                the routes
prisma/schema.prisma     database models (User and Preset)
scripts/smoke-test.js    tests all endpoints
```
