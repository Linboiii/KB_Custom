/**
 * End-to-end check of the auth + preset endpoints plus the main error cases.
 * Start the server first (npm run dev), then: npm run smoke
 */
const BASE = process.env.BASE_URL || "http://localhost:3000/api";

let failures = 0;
function check(label: string, condition: boolean, detail?: unknown) {
  console.log(`${condition ? "PASS" : "FAIL"}  ${label}`);
  if (!condition) {
    failures++;
    if (detail !== undefined) console.log("      ", JSON.stringify(detail));
  }
}

async function call(
  method: string,
  path: string,
  { body, token }: { body?: unknown; token?: string } = {}
): Promise<{ status: number; json: any }> {
  const res = await fetch(BASE + path, {
    method,
    headers: {
      "Content-Type": "application/json",
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
    },
    body: body === undefined ? undefined : typeof body === "string" ? body : JSON.stringify(body),
  });
  return { status: res.status, json: await res.json() };
}

const samplePreset = {
  name: "Cyberpunk 65",
  layoutType: "65%",
  alphaColor: "#1A1A2E",
  modifierColor: "#16213E",
  accentColor: "#FF2A6D",
  caseColor: "#0F0F1A",
  rgbMode: "RAINBOW_WAVE",
  rgbBrightness: 0.8,
  customKeycapsJson: JSON.stringify({ keys: { "r0c0": { color: "#05D9E8", label: "Esc", fnLabel: "`" } } }),
};

(async () => {
  const stamp = Date.now();
  const alice = { name: "Alice", email: `alice${stamp}@example.com`, password: "secret123" };
  const bob = { name: "Bob", email: `bob${stamp}@example.com`, password: "secret456" };

  // ---- Register ----
  let r = await call("POST", "/auth/register", { body: alice });
  check("register -> 201 + token", r.status === 201 && r.json.data?.token, r.json);
  check("register hides password", r.json.data?.user && !("password" in r.json.data.user), r.json);

  r = await call("POST", "/auth/register", { body: alice });
  check("register duplicate email -> 409", r.status === 409, r.json);

  r = await call("POST", "/auth/register", { body: { name: "A", email: "nope", password: "123" } });
  check(
    "register bad body -> 400 Validation error with 3 field errors",
    r.status === 400 && r.json.message === "Validation error" && r.json.errors?.length === 3,
    r.json
  );

  r = await call("POST", "/auth/register", { body: "{not json" });
  check("malformed JSON -> 400", r.status === 400, r.json);

  // ---- Login ----
  r = await call("POST", "/auth/login", { body: { email: alice.email.toUpperCase(), password: alice.password } });
  check("login (email case-insensitive) -> 200 + token", r.status === 200 && r.json.data?.token, r.json);
  const tokenA = r.json.data?.token;

  r = await call("POST", "/auth/login", { body: { email: alice.email, password: "wrongpass" } });
  check("login wrong password -> 401", r.status === 401, r.json);

  // ---- Me ----
  r = await call("GET", "/auth/me", { token: tokenA });
  check("me -> 200 with email", r.status === 200 && r.json.data?.user?.email === alice.email, r.json);

  r = await call("GET", "/auth/me");
  check("me without token -> 401", r.status === 401, r.json);

  r = await call("GET", "/auth/me", { token: "garbage" });
  check("me bad token -> 401", r.status === 401, r.json);

  // ---- Presets ----
  r = await call("GET", "/presets", { token: tokenA });
  check("list presets (empty) -> 200 []", r.status === 200 && Array.isArray(r.json.data) && r.json.data.length === 0, r.json);

  r = await call("POST", "/presets", { token: tokenA, body: samplePreset });
  check("create preset -> 201", r.status === 201 && r.json.data?.id, r.json);
  const presetId = r.json.data?.id;

  r = await call("POST", "/presets", {
    token: tokenA,
    body: { ...samplePreset, layoutType: "40%", alphaColor: "red", rgbBrightness: 3, customKeycapsJson: "[1,2" },
  });
  check("create preset bad fields -> 400 with 4 errors", r.status === 400 && r.json.errors?.length === 4, r.json);

  r = await call("GET", "/presets", { token: tokenA });
  check("list presets -> 1 item", r.status === 200 && r.json.data?.length === 1, r.json);

  r = await call("PUT", `/presets/${presetId}`, { token: tokenA, body: { name: "Cyberpunk v2", rgbMode: "PULSING" } });
  check("update preset (partial) -> 200", r.status === 200 && r.json.data?.name === "Cyberpunk v2" && r.json.data?.rgbMode === "PULSING", r.json);

  r = await call("PUT", `/presets/${presetId}`, { token: tokenA, body: {} });
  check("update with empty body -> 400", r.status === 400, r.json);

  r = await call("PUT", "/presets/abc", { token: tokenA, body: { name: "x" } });
  check("update with non-numeric id -> 400", r.status === 400, r.json);

  // ---- Ownership ----
  r = await call("POST", "/auth/register", { body: bob });
  const tokenB = r.json.data?.token;

  r = await call("GET", "/presets", { token: tokenB });
  check("bob cannot see alice's presets", r.status === 200 && r.json.data?.length === 0, r.json);

  r = await call("PUT", `/presets/${presetId}`, { token: tokenB, body: { name: "hacked" } });
  check("bob updating alice's preset -> 403", r.status === 403, r.json);

  r = await call("DELETE", `/presets/${presetId}`, { token: tokenB });
  check("bob deleting alice's preset -> 403", r.status === 403, r.json);

  // ---- Delete ----
  r = await call("DELETE", `/presets/${presetId}`, { token: tokenA });
  check("delete preset -> 200", r.status === 200, r.json);

  r = await call("DELETE", `/presets/${presetId}`, { token: tokenA });
  check("delete again -> 404", r.status === 404, r.json);

  console.log(failures === 0 ? "\nAll checks passed." : `\n${failures} check(s) failed.`);
  process.exit(failures === 0 ? 0 : 1);
})().catch((err) => {
  console.error("Could not reach the API. Is the server running? (npm start)\n", err.message);
  process.exit(1);
});
