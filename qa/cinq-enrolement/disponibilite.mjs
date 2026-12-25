// A GET can only check the public route. Never submit credentials or a token.
import assert from "node:assert/strict";
assert.equal(process.env.GITHUB_REPOSITORY,"kenzimayaka-glitch/NAXA");
assert.equal(process.env.RUNNER_ENVIRONMENT,"github-hosted");
const url="https://idupfjbkwjcavyisxteo.supabase.co/functions/v1/zipple-order-push?action=register";
try {
  const result=await fetch(url,{method:"GET",redirect:"error",signal:AbortSignal.timeout(10000)});
  await result.body?.cancel();
  const label=({405:"GET_REFUSED_AS_EXPECTED",404:"NOT_FOUND",401:"GATEWAY_AUTH_REQUIRED",403:"FORBIDDEN"})[result.status]??"UNCONFIRMED";
  console.log("ZIPPLE_REGISTER_GET",result.status,label,"no registration or dispatch");
  if(result.status!==405)process.exitCode=1;
} catch {
  console.error("ZIPPLE_REGISTER_GET UNAVAILABLE");
  process.exitCode=1;
}
