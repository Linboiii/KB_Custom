# KeyCraft API

This is the backend for my KeyCraft app. It handles user accounts, saving keyboard presets (with switch settings), the parts store and the shopping cart.

Built with Node.js + Express in **TypeScript**, Zod (validation), Prisma (database, using SQLite) and JWT (login tokens).

## Setup

You need Node.js 18 or newer.

```bash
cd backend
npm install
cp .env.example .env
npx prisma migrate dev
npm run db:seed
npm run dev
```

The server runs on `http://localhost:3000/api`. I used SQLite so you don't have to install a database, it just makes a `dev.db` file.

`npm run db:seed` adds the demo account (`billy@test.com` / `password123`), a starter preset and 16 parts for the store. You can run it again, it won't make duplicates.

If you get the error `@prisma/client did not initialize yet`, run `npx prisma generate` and start again.

Other commands I use:

- `npm run dev` runs the TypeScript code directly (with tsx) and restarts when I change a file
- `npm run build` compiles the TypeScript into JavaScript in `dist/`, then `npm start` runs that compiled version
- `npm run typecheck` checks all the types without building
- `npm run smoke` tests all the endpoints against the running server
- `npx prisma studio` opens the database in the browser so you can see the data

## Endpoints

Auth:

- `POST /api/auth/register` makes a new account. Needs `name`, `email`, `password` (at least 6 characters)
- `POST /api/auth/login` logs in with `email` and `password`, and gives back a token
- `GET /api/auth/me` returns the logged in user (needs token)

Presets (all need a token):

- `GET /api/presets` gets all your presets. You only get your own, not other people's
- `GET /api/presets/:id` gets one of your presets
- `POST /api/presets` saves a new preset
- `PUT /api/presets/:id` updates a preset. You can send just the fields you want to change
- `DELETE /api/presets/:id` deletes a preset

Parts store (no token needed):

- `GET /api/parts` lists all parts. Add `?category=PCB` (or `SWITCH`, `KEYCAP`, `CASE`) and/or `?search=walnut` to filter
- `GET /api/parts/:id` gets one part. `specs` is the parsed version of `specsJson`

Cart (all need a token, and every one sends back the whole cart with `items`, `itemsCount` and `totalPrice`):

- `GET /api/cart` shows your cart
- `POST /api/cart` adds a part: `{ "partId": 3, "quantity": 1 }`. If it's already in the cart the quantity goes up
- `PATCH /api/cart/:itemId` sets the quantity: `{ "quantity": 2 }`. Sending `0` removes it
- `DELETE /api/cart/:itemId` removes an item
- `POST /api/cart/checkout` pretend checkout (no payment). Lowers the stock, empties the cart and gives back a receipt with an `orderId`

For the protected ones, send the token in the header like this: `Authorization: Bearer <token>`.

### Preset fields

- `name`: 1 to 60 characters
- `layoutType`: `60%`, `65%`, `75%`, `TKL` or `100%`
- `alphaColor`, `modifierColor`, `accentColor`, `caseColor`: hex colors like `#FF2A6D`
- `rgbMode`: `OFF`, `SOLID`, `BREATHING`, `RAINBOW_WAVE` or `PULSING`
- `rgbBrightness`: number from 0 to 1
- `customKeycapsJson`: optional, a JSON string. The app puts extra stuff here like the RGB color, the case material and per-key colors/labels

Switch Lab fields (all optional when creating, the defaults are a lubed 55 g linear switch):

- `switchType`: `Linear`, `Tactile` or `Clicky`
- `switchHousing`: `Polycarbonate`, `Nylon`, `POM` or `UHMWPE`
- `switchStem`: `POM`, `Nylon`, `UHMWPE` or `LY`
- `springWeight`: whole number from 35 to 80 (grams)
- `isLubed`, `isFilmed`: true or false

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
- `403` you tried to change a preset or cart item that isn't yours
- `404` preset, part or cart item not found
- `409` email is already registered, or not enough stock for that many

## Testing with Postman

Import `KeyCraft_Postman_Collection.json` into Postman. It has all the endpoints plus some error cases, in 5 folders: Auth, Presets, Validation & Security, Parts Catalog and Cart.

The easiest way is to click the collection and press **Run**, it goes through everything in order and every request has tests. You can also send them one by one. Login saves the token automatically, so you don't have to copy paste it. Create Preset also saves the new id for Update and Delete, and the catalog/cart requests save the part and cart item ids the same way.

Demo account: `billy@test.com` / `password123`

## Using MySQL instead

1. In `prisma/schema.prisma` change `provider = "sqlite"` to `provider = "mysql"`
2. In `.env` change `DATABASE_URL` to `"mysql://USER:PASSWORD@localhost:3306/keycraft"`
3. Delete the `prisma/migrations` folder and run `npx prisma migrate dev --name init` again

## Folder structure

```
tsconfig.json            TypeScript settings (compiles src/ into dist/)
src/
  server.ts              starts the server
  app.ts                 sets up express and the routes
  lib/                   prisma client + small helpers
  types/express.d.ts     adds req.user etc. to Express's Request type
  middleware/validate.ts checks the request body with a Zod schema
  middleware/auth.ts     checks the JWT token
  middleware/error.ts    turns errors into JSON responses
  schemas/               the Zod schemas
  controllers/           the actual logic for each route
  routes/                the routes
prisma/schema.prisma     database models (User, Preset, Part, CartItem)
prisma/seed.ts           demo account, starter preset and the 16 store parts
scripts/smoke-test.ts    tests the main endpoints
```
