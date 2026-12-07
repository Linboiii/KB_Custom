# KeyCraft — Custom Mechanical Keyboard Configurator

Design a mechanical keyboard on your phone (layout, colorway, per-key paint, RGB lighting, keymap) and save your builds to the cloud.

| Folder | What it is |
| --- | --- |
| [`backend/`](backend/) | REST API: Node.js, Express 5, Zod, Prisma (SQLite), JWT. Includes the Postman collection. |
| [`keyConfig/`](keyConfig/) | Android app: Kotlin, Jetpack Compose (Material 3), MVVM, Retrofit, OkHttp, DataStore. |

## Run it

**1. Start the backend** (needs Node.js 18+):

```bash
cd backend
npm install
cp .env.example .env
npx prisma migrate dev --name init
npm start
```

The API runs at `http://localhost:3000/api`. See [backend/README.md](backend/README.md) for endpoints and the Postman collection.

**2. Run the app:** open the `keyConfig` folder in Android Studio and press Run on an emulator.

- The app talks to `http://10.0.2.2:3000/api/`, which is the emulator's address for your computer.
- On Android 17+, the app asks for **Nearby devices / local network** access on first launch. Allow it, or the app can't reach the dev server.
- On a real phone: set your computer's LAN IP in `ApiClient.BASE_URL` (`keyConfig/app/src/main/java/com/example/keyconfig/data/remote/ApiClient.kt`) and add the same IP to `keyConfig/app/src/main/res/xml/network_security_config.xml`.

From a terminal instead of Android Studio:

```bash
cd keyConfig
./gradlew installDebug
```

## App features

- **Login / Register.** The JWT is stored in Preferences DataStore and added to every request by an OkHttp `AuthInterceptor`. A 401 from the server logs you out automatically.
- **My Builds.** Lists your saved presets with a live keyboard preview. Open in Visualizer, Create New Build, Delete (with confirm), Logout, and pull to refresh.
- **Visualizer**
  - Layouts: 60%, 65%, 75%, TKL, 100%. The bigger ones scroll sideways.
  - 3D-style keycaps with the primary legend top-left and the FN legend bottom-right. Keys shrink and spring back when pressed.
  - Colorways: Cyberpunk, Botanical, Retro 9009, Stealth, Sakura. Color dots plus a full HSV/hex picker for Alphas, Modifiers, Accents and Case.
  - **Paint** mode: tap keys to color them one at a time.
  - **RGB**: Off, Solid, Breathing, Rainbow Wave, Pulsing, with a brightness slider and light color.
  - **Remap** mode: tap a key to edit its Layer 0 and Layer 1 (FN) legends in a bottom sheet. The Layer 0 / Layer 1 toggle highlights that layer's legends.
  - **Save / Update** to the cloud (POST for a new build, PUT for an existing one). Export PNG to Pictures/KeyCraft.
- **Readable errors.** Backend validation errors (Zod 400, 409 etc.) appear under the matching form field or in a snackbar.

## App code layout

```
keyConfig/app/src/main/java/com/example/keyconfig/
  MainActivity.kt            app root: session → Login/Register or Builds/Visualizer
  KeyCraftApp.kt             creates TokenStore, Retrofit API, repository
  Models.kt                  layouts (key matrix per layout), colorways, RGB modes
  BuildDesign.kt             build ⇄ backend Preset (incl. customKeycapsJson)
  KeyboardRenderer.kt        draws the board (keycaps, legends, lighting)
  KeyboardViewModel.kt       visualizer state, paint/remap tools, cloud save
  data/remote/               Retrofit API, DTOs, AuthInterceptor, error parsing
  data/local/TokenStore.kt   DataStore session
  data/KeyCraftRepository.kt single entry point for the UI
  ui/auth/                   Login + Register screens and ViewModel
  ui/builds/                 Saved Builds screen and ViewModel
  ui/visualizer/             KeyboardCanvas + Visualizer screen + remap sheet
  ui/common/                 chips, color swatches, color picker
```
