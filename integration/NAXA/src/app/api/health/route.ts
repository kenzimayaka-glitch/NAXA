export const dynamic = "force-dynamic";
export const revalidate = 0;

const headers = { "Cache-Control": "no-store, no-cache, must-revalidate" };

export async function GET(request: Request) {
  // Keep the Worker liveness probe independent from Auth.
  if (new URL(request.url).searchParams.get("check") !== "auth") {
    return Response.json({ ok: true, service: "naxa" }, { headers });
  }

  const unavailable = () => Response.json({ ok: false, service: "naxa", auth: false }, { status: 503, headers });
  const url = process.env.NEXT_PUBLIC_SUPABASE_URL;
  const key = process.env.NEXT_PUBLIC_SUPABASE_ANON_KEY;
  if (!url || !key) return unavailable();
  try {
    const response = await fetch(url.replace(/\/+$/, "") + "/auth/v1/health", {
      headers: { apikey: key, Accept: "application/json" },
      cache: "no-store",
      redirect: "error",
      signal: AbortSignal.timeout(2500),
    });
    if (!response.ok) return unavailable();
    const health = await response.json();
    if (typeof health?.version !== "string" || !health.version) return unavailable();
    return Response.json({ ok: true, service: "naxa", auth: true }, { headers });
  } catch {
    return unavailable();
  }
}
