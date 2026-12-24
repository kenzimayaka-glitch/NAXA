const HOST = "naxa-plus.naxa-home.workers.dev";
const PATH = "/.well-known/assetlinks.json";
const HEX_256 = /^[A-Fa-f0-9]{64}$/;

export function androidAssetLinks(req, env) {
  const url = new URL(req.url);
  if (url.protocol !== "https:" || url.port || url.hostname !== HOST || url.pathname !== PATH || url.search || !["GET", "HEAD"].includes(req.method)) return null;
  const fingerprint = env?.NAXA_ANDROID_SIGNING_CERT_SHA256;
  if (typeof fingerprint !== "string" || fingerprint.length !== 64 || !HEX_256.test(fingerprint)) return null;
  const cert = fingerprint.toUpperCase().match(/.{2}/g).join(":");
  const body = [{relation:["delegate_permission/common.handle_all_urls"],target:{namespace:"android_app",package_name:"cm.naxa.app",sha256_cert_fingerprints:[cert]}}];
  return new Response(req.method === "HEAD" ? null : JSON.stringify(body), {status:200,headers:{"Content-Type":"application/json","Cache-Control":"public, max-age=300"}});
}
