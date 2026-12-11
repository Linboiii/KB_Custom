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

**Build showcase.** Your saved builds show up in a 2 column grid with a small preview of each keyboard. From here you can load a build, delete it, or start a new one. Pull down to refresh.

**Configurator.** This is the main screen. The keyboard sits on a deskmat at the top and the controls are at the bottom, split into 4 tabs:

- Colorway: 5 preset kits (Cyberpunk, Botanical, Retro 9009, Stealth, Sakura), or pick your own colors for the alphas, mods and accents. There's also a brush to paint single keys.
- Case: 5 case materials (anodized aluminum, frosted polycarbonate, brass, navy, matte carbon).
- RGB: Off, Solid, Breathing, Rainbow Wave and Pulsing, plus color, brightness and animation speed.
- Keymap: tap a key to see its ID and what it does on layer 0 and layer 1 (FN), then edit it.

Other stuff: 5 layouts (60%, 65%, 75%, TKL, 100%), keys animate when you press them, zoom on the board, and you can export the keyboard as a PNG. Save sends a POST for a new build and a PUT when you update an existing one.

**Errors.** If the backend rejects something (like a wrong email format or an email that's already registered), the message shows under the right input field or as a snackbar.

## Where things are in the app

```
keyConfig/app/src/main/java/com/example/keyconfig/
  MainActivity.kt          decides which screen to show (login or builds)
  KeyCraftApp.kt           sets up the API, token storage and repository
  Models.kt                layouts, colorways, RGB modes, case materials
  BuildDesign.kt           converts a build to/from the backend preset format
  KeyboardRenderer.kt      draws the keyboard (case, keycaps, lighting)
  KeyboardViewModel.kt     state for the configurator + saving
  data/remote/             Retrofit API, request/response classes, interceptor
  data/local/              DataStore for the login token
  data/KeyCraftRepository  the screens talk to this, not to Retrofit directly
  ui/auth/                 login + register
  ui/builds/               saved builds grid
  ui/visualizer/           keyboard canvas + configurator screen
  ui/common/               shared buttons, sliders, color picker
  ui/theme/                colors and fonts
```
