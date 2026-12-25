// Server only. A separate, private direct-call SFU is reachable only behind
// createMediaProxy. Neither the opaque login credential nor its database digest
// is included in the LiveKit grant. Both sessions must still possess the call.
const uuid = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/;
const hex = /^[0-9a-f]{64}$/;
const encoder = new TextEncoder();

export async function directSessionBinding(room, sessionId) {
  const digest = await crypto.subtle.digest("SHA-256", encoder.encode(room + ":" + sessionId));
  return Array.from(new Uint8Array(digest), n => n.toString(16).padStart(2,"0")).join("");
}

// Authorization source for both issuance and continuous proxy revalidation.
// The application must never expose this service-role adapter to the client.
export function createWideMeetDirectAdmission({supabaseUrl, serviceKey, fetcher = fetch}) {
  const base = new URL(supabaseUrl);
  if (!(base.protocol === "https:" || (base.protocol === "http:" && base.hostname === "127.0.0.1"))
      || base.username || base.password || base.search || base.hash || base.pathname !== "/"
      || typeof serviceKey !== "string" || !serviceKey) throw Error("Invalid private call backend");
  async function read(path, body = undefined) {
    const r = await fetcher(new URL("/rest/v1/" + path,base), {
      method: body ? "POST" : "GET",
      headers: {apikey:serviceKey, Authorization:"Bearer " + serviceKey, "Content-Type":"application/json"},
      body: body ? JSON.stringify(body) : undefined,
      cache:"no-store", redirect:"error", signal:AbortSignal.timeout(3000),
    });
    if (!r.ok) throw Error("Private call authorization unavailable");
    return r.json();
  }
  return async grant => {
    if (grant?.app !== "wm" || !uuid.test(grant.identity) || !hex.test(grant.sessionHash)
        || typeof grant.room !== "string" || !grant.room.startsWith("wm-direct-")) return null;
    const id = grant.room.slice("wm-direct-".length);
    if (!uuid.test(id)) return null;
    const rows = await read("wm_direct_calls?select=caller_id,callee_id,caller_session,callee_session,workspace_id,kind"
      + "&id=eq." + id + "&state=eq.accepted&limit=1");
    const c = rows?.[0];
    if (!c || !["audio","video"].includes(c.kind) || !uuid.test(c.workspace_id)) return null;
    const isCaller = c.caller_id === grant.identity;
    if (!isCaller && c.callee_id !== grant.identity) return null;
    const sid = isCaller ? c.caller_session : c.callee_session;
    if (!uuid.test(sid) || await directSessionBinding(grant.room,sid) !== grant.sessionHash) return null;
    const sources = c.kind === "video" ? ["microphone","camera"] : ["microphone"];
    if (grant.sources?.some(s => !sources.includes(s))) return null;
    const devices = await read("wm_device_sessions?select=token_hash,expires_at&id=eq." + sid
      + "&account_id=eq." + grant.identity + "&workspace_id=eq." + c.workspace_id + "&revoked_at=is.null&limit=1");
    const device = devices?.[0];
    if (!device || !hex.test(device.token_hash)) return null;
    // Under the DB identity lock this expires the call if either bound device,
    // enterprise membership or account has been revoked. Never infer from the list.
    const current = await read("rpc/wm_direct_call_action", {
      p_action:"center-call-read", p_hash:device.token_hash, p_data:{call_id:id},
    });
    if (current?.state !== "accepted" || current.id !== id || current.kind !== c.kind
        || current.peer_id !== (isCaller ? c.callee_id : c.caller_id)) return null;
    const endMs = Math.min(Date.parse(current.deadline),Date.parse(device.expires_at));
    if (!Number.isSafeInteger(endMs) || endMs <= Date.now()) return null;
    return {app:"wm",room:grant.room,identity:grant.identity,kind:c.kind,sources,
      canPublish:true,enabled:true,admitted:true,status:"open",endMs};
  };
}

const b64url = bytes => btoa(String.fromCharCode(...bytes)).replace(/\+/g,"-").replace(/\//g,"_").replace(/=+$/,"");
const encode = obj => b64url(encoder.encode(JSON.stringify(obj)));

export async function issueDirectJoin({admission,sessionHash,key,secret,endpoint}) {
  const url = new URL(endpoint);
  if (url.protocol !== "wss:" || url.username || url.password || url.search || url.hash || url.pathname !== "/"
      || !/^[A-Za-z0-9_-]{8,128}$/.test(key) || !secret || secret.length < 32
      || !hex.test(sessionHash)) throw Error("Private media unavailable");
  const now = Date.now();
  const exp = Math.floor(Math.min(now + 60000,admission.endMs) / 1000);
  if (!Number.isSafeInteger(exp) || exp * 1000 <= now) throw Error("Private media expired");
  const header = encode({alg:"HS256",typ:"JWT"});
  const claims = encode({
    iss:key,sub:admission.identity,nbf:Math.floor(now/1000)-2,exp,wm_session_hash:sessionHash,
    video:{room:admission.room,roomJoin:true,canPublish:true,canSubscribe:true,canPublishData:false,
      canUpdateOwnMetadata:false,canPublishSources:admission.sources,roomAdmin:false,roomCreate:false,
      roomList:false,roomRecord:false},
  });
  const signingKey = await crypto.subtle.importKey("raw",encoder.encode(secret),{name:"HMAC",hash:"SHA-256"},false,["sign"]);
  const payload = header + "." + claims;
  const signature = await crypto.subtle.sign("HMAC",signingKey,encoder.encode(payload));
  return {url:url.origin,token:payload + "." + b64url(new Uint8Array(signature)),expires_at:exp*1000,kind:admission.kind};
}
