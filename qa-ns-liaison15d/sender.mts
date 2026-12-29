import assert from 'node:assert/strict'
import {randomUUID} from 'node:crypto'
export type PushPlatform = "android" | "web";
export type InboxState = "sent" | "read" | "actioned";

export interface SafeNotificationPayload {
  title: string;
  body: string;
  route?: string;
}

export function normalizePushPlatform(value: unknown): PushPlatform {
  if (value === "android" || value === "web") return value;
  throw new Error("INVALID_PUSH_PLATFORM");
}

export function normalizePushToken(value: unknown): string {
  if (typeof value !== "string") throw new Error("INVALID_PUSH_TOKEN");
  const token = value.trim();
  if (token.length < 30 || token.length > 4096 || /\s/.test(token)) {
    throw new Error("INVALID_PUSH_TOKEN");
  }
  return token;
}

export function normalizeNotificationPayload(input: Record<string, unknown>): SafeNotificationPayload {
  const title = typeof input.title === "string" ? input.title.trim() : "";
  const body = typeof input.body === "string" ? input.body.trim() : "";
  const route = typeof input.route === "string" ? input.route.trim() : undefined;
  if (title.length < 1 || title.length > 80) throw new Error("INVALID_NOTIFICATION_TITLE");
  if (body.length < 1 || body.length > 180) throw new Error("INVALID_NOTIFICATION_BODY");
  if (route !== undefined && (!/^\/[A-Za-z0-9_-]+(?:\/[A-Za-z0-9_-]+)*\/?$/.test(route) || route.length > 121)) {
    throw new Error("INVALID_NOTIFICATION_ROUTE");
  }
  return route === undefined ? { title, body } : { title, body, route };
}

export function shouldRevokePushToken(errorCode: string): boolean {
  return errorCode === "UNREGISTERED" || errorCode === "SENDER_ID_MISMATCH";
}

export function retryablePushFailure(errorCode: string): boolean {
  return errorCode === "NOTIFICATION_DATABASE_ERROR" ||
    errorCode === "FCM_TEMPORARY_UNAVAILABLE" ||
    errorCode === "FCM_AUTH_TEMPORARY" ||
    errorCode === "NO_ACTIVE_PUSH_TOKEN";
}

export function inboxTransition(current: InboxState, next: "read" | "actioned"): InboxState {
  if (current === "actioned") return "actioned";
  if (next === "actioned") return "actioned";
  return current === "sent" ? "read" : current;
}

export function safeWorkerLimit(value: unknown): number {
  if (typeof value !== "number" || !Number.isInteger(value)) return 25;
  return Math.min(100, Math.max(1, value));
}

export type FcmServiceAccount = { project_id: string; client_email: string; private_key: string; token_uri: string };
export const FCM_OAUTH_TOKEN_URL = "https://oauth2.googleapis.com/token";

// NAXA Pharmacy's project is intentionally excluded from this application.
export function validateFcmServiceAccount(raw: string, expectedProject: string): FcmServiceAccount {
  const project = expectedProject.trim();
  if (!/^[a-z][a-z0-9-]{4,28}[a-z0-9]$/.test(project) || project === "naxatechnologie") {
    throw new Error("FCM_DEDICATED_PROJECT_REQUIRED");
  }
  let account: Record<string, unknown>;
  try {
    const parsed: unknown = JSON.parse(raw);
    if (!parsed || typeof parsed !== "object" || Array.isArray(parsed)) throw new Error();
    account = parsed as Record<string, unknown>;
  } catch { throw new Error("FCM_CREDENTIALS_NOT_CONFIGURED"); }
  if (account.project_id !== project) throw new Error("FCM_PROJECT_MISMATCH");
  if (typeof account.client_email !== "string" || !account.client_email.endsWith("@" + project + ".iam.gserviceaccount.com") ||
      typeof account.private_key !== "string" || !account.private_key.includes("-----BEGIN PRIVATE KEY-----") ||
      !account.private_key.includes("-----END PRIVATE KEY-----")) throw new Error("FCM_CREDENTIALS_NOT_CONFIGURED");
  if (account.token_uri !== undefined && account.token_uri !== FCM_OAUTH_TOKEN_URL) throw new Error("FCM_OAUTH_ENDPOINT_INVALID");
  return { project_id: project, client_email: account.client_email, private_key: account.private_key, token_uri: FCM_OAUTH_TOKEN_URL };
}

/** FCM HTTP 200 alone is not a device acceptance receipt. */
export function confirmedFcmReference(result:unknown,projectId:string):string {
  const name=result&&typeof result==="object"&&!Array.isArray(result)?(result as Record<string,unknown>).name:undefined;
  const prefix="projects/"+projectId+"/messages/";
  if(typeof name!=="string"||!name.startsWith(prefix)||!/^[A-Za-z0-9_:%.-]{1,256}$/.test(name.slice(prefix.length)))throw Error("FCM_TEMPORARY_UNAVAILABLE");
  return name;
}

// Map documented FCM codes to the bounded internal retry/revocation policy.
export function classifyFcmFailure(status:number,result:unknown):string {
 const e=result&&typeof result==="object"?(result as Record<string,unknown>).error:undefined;
 const error=e&&typeof e==="object"?e as Record<string,unknown>:{};
 const details=Array.isArray(error.details)?error.details:[];
 const detail=details.find(x=>x&&typeof x==="object"&&typeof (x as Record<string,unknown>).errorCode==="string") as Record<string,unknown>|undefined;
 const code=detail?.errorCode??error.status;
 if(code==="UNREGISTERED"||code==="SENDER_ID_MISMATCH")return code;
 if(code==="QUOTA_EXCEEDED"||code==="RESOURCE_EXHAUSTED"||code==="UNAVAILABLE"||code==="INTERNAL"||status===429||status>=500)return "FCM_TEMPORARY_UNAVAILABLE";
 if(code==="UNAUTHENTICATED"||code==="THIRD_PARTY_AUTH_ERROR"||status===401)return "FCM_AUTH_TEMPORARY";
 if(code==="INVALID_ARGUMENT")return code;
 return "FCM_REJECTED";
}

type PushScope = { orgId: string; memberId: string; deviceId: string };
type PushRest = (path: string, init?: RequestInit) => Promise<unknown>;
const bindingId = /^[0-9a-f]{8}-(?:[0-9a-f]{4}-){3}[0-9a-f]{12}$/i;
export function validPushId(id: unknown): id is string {
  return typeof id === "string" && bindingId.test(id);
}

function bindingQuery(scope: PushScope, id: string) {
  if (![scope.orgId, scope.memberId, scope.deviceId, id].every(validPushId)) {
    throw Error("PUSH_BINDING_UNCONFIRMED");
  }
  return new URLSearchParams({
    id: "eq." + id.toLowerCase(), org_id: "eq." + scope.orgId, member_id: "eq." + scope.memberId,
    device_id: "eq." + scope.deviceId,
    select: "id,org_id,member_id,device_id,status,revoked_at", limit: "2",
  });
}

function scopedBinding(rows: unknown, scope: PushScope, id: string) {
  const row = Array.isArray(rows) && rows.length === 1 ? rows[0] : null;
  if (!row || row.id !== id.toLowerCase() || row.org_id !== scope.orgId ||
      row.member_id !== scope.memberId || row.device_id !== scope.deviceId) {
    throw Error("PUSH_BINDING_UNCONFIRMED");
  }
  return row as Record<string, unknown>;
}

// Registration can transfer the same record to another account/device.
// Check the persisted version before the app marks registration complete.
export async function confirmPushBinding(
  rest: PushRest, scope: PushScope, id: unknown, platform: PushPlatform,
  encrypted: { token_iv: string; token_fingerprint: string },
): Promise<void> {
  if (!validPushId(id)) throw Error("PUSH_BINDING_UNCONFIRMED");
  const q = bindingQuery(scope, id);
  q.set("select", "id,org_id,member_id,device_id,status,revoked_at,platform,token_fingerprint,token_iv");
  const row = scopedBinding(await rest("ns_push_tokens?" + q), scope, id);
  if (row.status !== "active" || row.revoked_at !== null || row.platform !== platform ||
      row.token_fingerprint !== encrypted.token_fingerprint || row.token_iv !== encrypted.token_iv) {
    throw Error("PUSH_BINDING_UNCONFIRMED");
  }
}

export async function revokeBoundPush(rest: PushRest, scope: PushScope, id: string): Promise<boolean> {
  const q = bindingQuery(scope, id);
  // Never PATCH by token ID alone. The owner might have changed since the last read.
  const endpoint = "ns_push_tokens?";
  const active = new URLSearchParams(q);
  active.delete("limit");
  active.set("status", "eq.active");
  active.set("revoked_at", "is.null");
  let rows = await rest(endpoint + active, {
    method: "PATCH", headers: { Prefer: "return=representation" },
    body: JSON.stringify({ status: "revoked", revoked_at: new Date().toISOString() }),
  });
  if (Array.isArray(rows) && rows.length === 0) {
    // A legitimate retry is acknowledged without rewriting its original timestamp.
    rows = await rest(endpoint + q);
    if (Array.isArray(rows) && rows.length === 0) return false;
  }
  const row = scopedBinding(rows, scope, id);
  if (row.status !== "revoked" || typeof row.revoked_at !== "string" || !Number.isFinite(Date.parse(row.revoked_at))) {
    throw Error("PUSH_REVOCATION_UNCONFIRMED");
  }
  return true;
}

// Re-read the current claim using the same database policy immediately before
// sending. This also checks session expiry, device revocation and reassignment.
export function pendingBindingStillCurrent(
  rows: unknown, id: string, iv: string, ciphertext: string,
): boolean {
  if (!Array.isArray(rows) || !validPushId(id) || !iv || !ciphertext) {
    throw Error("PUSH_TARGET_UNCONFIRMED");
  }
  const matches = rows.filter(row => row && row.id === id);
  if (matches.length > 1) throw Error("PUSH_TARGET_UNCONFIRMED");
  return matches.length === 1 && matches[0].token_iv === iv &&
    matches[0].token_ciphertext === ciphertext;
}

export function confirmedPushSummary(value: unknown, projectId: string) {
  if (!value || typeof value !== "object" || Array.isArray(value)) throw Error("PUSH_SUMMARY_UNCONFIRMED");
  const { pending, accepted, rejected, provider_reference } = value as Record<string,unknown>;
  if (typeof pending !== "number" || typeof accepted !== "number" || typeof rejected !== "number" ||
      ![pending, accepted, rejected].every(n => Number.isSafeInteger(n) && n >= 0)) {
    throw Error("PUSH_SUMMARY_UNCONFIRMED");
  }
  const reference = accepted > 0 ? confirmedFcmReference({name:provider_reference}, projectId) : null;
  return { pending, accepted, rejected, reference };
}

/** A failed lookup never constitutes a provider response, even on the last attempt. */
export async function withCurrentPushBinding(
  reread: () => Promise<unknown>, id: string, iv: string, ciphertext: string,
  deliver: () => Promise<void>,
): Promise<void> {
  const current = await reread();
  if (pendingBindingStillCurrent(current, id, iv, ciphertext)) await deliver();
}

type Json=Record<string,unknown>
class ApiError extends Error {
 constructor(status,code){super(code);this.status=status;this.code=code}
}
async function sendFcm(accessToken: string, projectId: string, token: string, eventCode: string, notificationId: string, payload: Json) {
  const safe = normalizeNotificationPayload(payload);
  const data: Record<string, string> = {
    event_code: eventCode.slice(0, 80),
    notification_id: notificationId,
  };
  if (safe.route) data.route = safe.route;
  const response = await fetch("https://fcm.googleapis.com/v1/projects/" + encodeURIComponent(projectId) + "/messages:send", {
    redirect: "error",
    method: "POST",
    headers: { Authorization: "Bearer " + accessToken, "Content-Type": "application/json" },
    body: JSON.stringify({ message: { token, notification: { title: safe.title, body: safe.body }, data } }),
  });
  const result = await response.json().catch(() => null) as Json | null;
  if (!response.ok) {
    throw new ApiError(502, classifyFcmFailure(response.status,result));
  }
  return confirmedFcmReference(result,projectId);
}
const project='lab-only',record=randomUUID(),recipient=randomUUID(),key=randomUUID()
const ref='projects/'+project+'/messages/'+record
let envelope,calls=0,wrong=false
async function fetch(target,options){
 assert.equal(target,'https://fcm.googleapis.com/v1/projects/'+project+'/messages:send')
 assert.equal(options.redirect,'error')
 assert.equal(options.headers.Authorization,'Bearer '+key)
 calls++
 envelope=JSON.parse(options.body).message
 return Response.json({name:wrong?'projects/other/messages/'+record:ref})
}
const row={id:randomUUID(),token_iv:randomUUID(),token_ciphertext:randomUUID()}
const send=async(event,route)=>sendFcm(key,project,recipient,event,record,{title:'QA',body:'TEST',route,ignored:'discard'})
for(const event of ['invoice.paid','appointment.failed','security.critical','ai_coach','subscription.payment_failed','information']){
 await withCurrentPushBinding(async()=>[row],row.id,row.token_iv,row.token_ciphertext,async()=>{
   assert.equal(await send(event,'/notifications'),ref)
   assert.deepEqual(envelope,{token:recipient,notification:{title:'QA',body:'TEST'},data:{event_code:event,notification_id:record,route:'/notifications'}})
 })
}
assert.equal(calls,6)
for(const rows of [[],[{...row,token_iv:randomUUID()}],[{...row,token_ciphertext:randomUUID()}]]){
 await withCurrentPushBinding(async()=>rows,row.id,row.token_iv,row.token_ciphertext,async()=>assert.fail('obsolete target'))
}
await assert.rejects(send('security.critical','https://invalid.invalid'),/INVALID_NOTIFICATION_ROUTE/)
assert.equal(calls,6)
wrong=true
await assert.rejects(send('security.critical','/notifications'),/FCM_TEMPORARY_UNAVAILABLE/)
console.log('PASS historical sender -> six envelopes, stale targets, foreign receipt and external navigation refused, no network')
