// Run in an isolated Node 22.18+ process. These are HTTP contract tests;
// PostgREST is stubbed, its actual authorization is tested by isolated-centers.sh.
import { test, after } from "node:test";
import assert from "node:assert/strict";
import { createHash, randomBytes } from "node:crypto";

const base = "http://127.0.0.1:54321";
const access = randomBytes(32).toString("hex");
const p_hash = createHash("sha256").update(access).digest("hex");
const flags = new Map(Object.entries({
  SUPABASE_URL: base,
  SUPABASE_SERVICE_ROLE_KEY: "fixture-service",
  SUPABASE_ANON_KEY: "fixture-anon",
  WM_AUTH_QUALIFIED: "true",
  WM_WORKSPACE_CENTERS_QUALIFIED: "true",
}));
let handler, expired = false, mustReset = false, deny = false;
const calls = [];
const originalFetch = globalThis.fetch;
globalThis.Deno = {
  env: { get: key => flags.get(key) },
  serve(fn) { handler = fn; },
};
globalThis.fetch = async (url, init) => {
  if (!url.startsWith(base + "/rest/v1/rpc/")) throw Error("Unexpected service");
  const rpc = url.split("/").at(-1);
  const body = JSON.parse(init.body);
  calls.push({ rpc, body, method: init.method, auth: init.headers.Authorization });
  if (rpc === "wm_session_context") {
    return Response.json(expired ? [] : [{ password_change_required: mustReset }]);
  }
  return Response.json(deny ? null : { ok: true });
};
after(() => {
  delete globalThis.Deno;
  globalThis.fetch = originalFetch;
});
await import("../../supabase/functions/widemeet-auth/index.ts");
const invoke = async (action, data = {}, token = access) => {
  calls.length = 0;
  const response = await handler(new Request("http://localhost/identity", {
    method: "POST",
    headers: { authorization: "Bearer " + token, "content-type": "application/json" },
    body: JSON.stringify({ app_id: "WIDEMEET", action, data }),
  }));
  assert.equal(response.headers.get("cache-control"), "no-store");
  return response;
};
const callId = { call_id: crypto.randomUUID() };
const actions = {
  "center-presence": {},
  "center-presence-beat": {},
  "center-presence-save": { visible: false },
  "center-call-list": {},
  "center-call-request": { ...callId, peer_id: crypto.randomUUID(), kind: "audio" },
  "center-call-read": callId,
  "center-call-accept": callId,
  "center-call-decline": callId,
  "center-call-cancel": callId,
  "center-call-end": callId,
};
test("Direct signaling is off by default and existing workspace gate remains mandatory", async () => {
  for (const action of Object.keys(actions).filter(x => x.startsWith("center-call-"))) {
    assert.equal((await invoke(action, actions[action])).status, 503);
    assert.deepEqual(calls.map(x => x.rpc), ["wm_session_context"]);
  }
  flags.set("WM_DIRECT_CALL_SIGNAL_QUALIFIED", "true");
  flags.set("WM_WORKSPACE_CENTERS_QUALIFIED", "false");
  for (const action of Object.keys(actions)) {
    assert.equal((await invoke(action, actions[action])).status, 503);
    assert.deepEqual(calls.map(x => x.rpc), ["wm_session_context"]);
  }
  flags.set("WM_WORKSPACE_CENTERS_QUALIFIED", "true");
  assert.equal((await invoke("center-call-grant",callId)).status,503);
  assert.deepEqual(calls.map(x=>x.rpc),["wm_session_context"]);
});
test("All ten routes require valid session, expected RPC and scope decision", async () => {
  flags.set("WM_DIRECT_CALL_SIGNAL_QUALIFIED", "true");
  for (const [action, data] of Object.entries(actions)) {
    assert.equal((await invoke(action, data, "invalid")).status, 401);
    assert.equal(calls.length, 0);
    expired = true;
    assert.equal((await invoke(action, data)).status, 403);
    assert.equal(calls.length, 1);
    expired = false;
    mustReset = true;
    assert.equal((await invoke(action, data)).status, 403);
    assert.equal(calls.length, 1);
    mustReset = false;
    deny = true;
    assert.equal((await invoke(action, data)).status, 403);
    deny = false;
    const response = await invoke(action, data);
    assert.equal(response.status, 200);
    assert.deepEqual(await response.json(), { ok: true });
    const rpc = action.startsWith("center-call-") ? "wm_direct_call_action" : "wm_workspace_center";
    const transport = { method: "POST", auth: "Bearer fixture-service" };
    assert.deepEqual(calls, [
      { ...transport, rpc: "wm_session_context", body: { p_hash } },
      { ...transport, rpc, body: { p_hash, p_action: action, p_data: data } },
    ]);
  }
});
test("Unknown routes and malformed payloads never reach the RPC layer", async () => {
  for (const [name, data] of [["center-call-join", {}], ["center-presence-now", {}],
      ["center-presence-save", []], ["center-call-request", "invalid"]]) {
    assert.equal((await invoke(name, data)).status, 400);
    assert.equal(calls.length, 0);
  }
});
test("Existing contacts, company, periodic and chat routes retain their RPCs", async () => {
  for (const [name, rpc] of [["center-contacts", "wm_workspace_center"],
      ["center-company-list", "wm_company_action"], ["center-periodic-list", "wm_periodic_action"],
      ["center-thread", "wm_workspace_center"]]) {
    assert.equal((await invoke(name)).status, 200);
    assert.equal(calls[1].rpc, rpc);
  }
});
