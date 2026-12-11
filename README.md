# KeyCraft

KeyCraft is my custom mechanical keyboard configurator. You can design a keyboard on your phone (layout, keycap colors, case, RGB, keymap) and save your builds to your account, so they're still there next time you log in.

The project has 2 parts:

- `backend/` is the REST API. Node.js, Express written in TypeScript, Zod for validation, Prisma with SQLite, and JWT for login.
- `keyConfig/` is the Android app. Kotlin with Jetpack Compose, MVVM, Retrofit and DataStore.

## How to run

### 1. Backend

You need Node.js 18 or newer.

```bash
cd backend
npm install
cp .env.example .env
npx prisma migrate dev
npm run db:seed
npm run dev
```

If it works you'll see the server running on `http://localhost:3000`. More details about the API are in [backend/README.md](backend/README.md).

### 2. Android app

Open the `keyConfig` folder in Android Studio and run it on the emulator. Make sure the backend is already running first.

Some things I ran into while testing:

- The emulator can't use `localhost` to reach my laptop, so the app uses `http://10.0.2.2:3000/api/` instead (that's the emulator's address for the host computer).
- On Android 17 the app asks for "Nearby devices" permission when it opens. You have to allow it, otherwise it can't connect to the local server.
- If you want to run it on a real phone, change `BASE_URL` in `data/remote/ApiClient.kt` to your laptop's IP, and add that IP to `res/xml/network_security_config.xml`.

You can also install it from the terminal:

```bash
cd keyConfig
./gradlew installDebug
```

## What the app can do

**Login and Register.** After login the token is saved with DataStore, so you stay logged in after closing the app. An interceptor adds the token to every request. If the token expires (server returns 401) it logs you out.

After login there's a bottom bar with 4 tabs: **Board**, **Switch Lab**, **Parts Store** and **My Builds**. Board and Switch Lab work on the same build, so a switch you tune shows up on the board straight away. Logging out clears everything on screen, so the next account starts fresh.

**My Builds.** Your saved builds show up in a 2 column grid with a small preview of each keyboard and a switch badge (like `Tactile 62g • Lubed • Filmed`). From here you can open a build in the studio, delete it, or start a new one. Pull down to refresh.

**Board.** The keyboard sits on a deskmat at the top and the controls are at the bottom, split into 4 sections:

- Colorway: 5 preset kits (Cyberpunk, Botanical, Retro 9009, Stealth, Sakura), or pick your own colors for the alphas, mods and accents. There's also a brush to paint single keys.
- Case: 5 case materials (anodized aluminum, frosted polycarbonate, brass, navy, matte carbon).
- RGB: Off, Solid, Breathing, Rainbow Wave and Pulsing, plus color, brightness and animation speed.
- Keymap: tap a key to see its ID and what it does on layer 0 and layer 1 (FN), then edit it.

Other stuff: 5 layouts (60%, 65%, 75%, TKL, 100%), keys animate when you press them, pinch or tap to zoom, and you can export the keyboard as a PNG. Save opens a summary of the board and the switch settings, then sends a POST for a new build or a PUT when you update one.

**Switch Lab.** A drawn cross-section of a switch. Tap it and the stem presses down, the spring squashes, the contact leaf lights up and it plays a click/thock sound. You pick the type (Linear, Tactile, Clicky), spring weight (35–80 g), housing, stem, lube and film, and the sound bars (thock, clack, smoothness, tactility) update live.

**Parts Store.** 2 column grid of PCBs, switches, keycaps and cases with search and category filters. Each part can go in your cart, or you can press TRY to put it on your board (a switch changes the Switch Lab settings, a keycap set changes the colors, and so on). The cart belongs to your account. You can change quantities, remove items and check out to get a receipt.

**Errors.** If the backend rejects something (like a wrong email format or an email that's already registered), the message shows under the right input field or as a snackbar.

## Where things are in the app

```
keyConfig/app/src/main/java/com/example/keyconfig/
  MainActivity.kt          decides which screen to show (login or the app)
  ui/MainScaffold.kt       bottom bar with the 4 tabs (Navigation Compose)
  KeyCraftApp.kt           sets up the API, token storage and repository
  Models.kt                layouts, colorways, RGB modes, case materials
  BuildDesign.kt           converts a build to/from the backend preset format
  KeyboardRenderer.kt      draws the keyboard (case, keycaps, lighting)
  KeyboardViewModel.kt     state for the board + switch lab + saving
  SwitchSpec.kt            switch options and the numbers behind the sound bars
  SwitchSound.kt           makes the switch sound in code
  data/remote/             Retrofit API, request/response classes, interceptor
  data/local/              DataStore for the login token
  data/KeyCraftRepository  the screens talk to this, not to Retrofit directly
  ui/auth/                 login + register
  ui/builds/               saved builds grid
  ui/visualizer/           keyboard canvas, Board screen, Switch Lab screen
  ui/shop/                 parts store, cart sheet
  ui/common/               shared buttons, sliders, color picker
  ui/theme/                colors and fonts
```
