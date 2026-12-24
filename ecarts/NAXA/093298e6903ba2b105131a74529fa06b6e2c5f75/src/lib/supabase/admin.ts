import { createClient } from "@supabase/supabase-js";

export function supabaseAdmin() {
  const supabaseUrl = process.env.NEXT_PUBLIC_SUPABASE_URL;
  // Preview/Development must use a secret created in their own Replay project.
  // The legacy Production service-role key is a fallback only inside a
  // Production deployment; it must never be inherited by tests or previews.
  const supabaseSecretKey =
    process.env.SUPABASE_SECRET_KEY ||
    (process.env.VERCEL_ENV === "production"
      ? process.env.SUPABASE_SERVICE_ROLE_KEY
      : undefined);

  if (!supabaseUrl || !supabaseSecretKey) {
    throw new Error("Supabase Admin is not configured on the server.");
  }

  // New sb_secret_* API keys are opaque keys, not JWTs. Send them only
  // through the apikey header; never mirror them into Authorization: Bearer.
  const globalOptions = supabaseSecretKey.startsWith("sb_secret_")
    ? {
        fetch: (input: RequestInfo | URL, init?: RequestInit) => {
          const headers = new Headers(init?.headers);
          headers.delete("Authorization");
          headers.set("apikey", supabaseSecretKey);
          return fetch(input, { ...init, headers });
        },
      }
    : undefined;

  return createClient(
    supabaseUrl,
    supabaseSecretKey,
    {
      auth: { persistSession: false, autoRefreshToken: false, detectSessionInUrl: false },
      ...(globalOptions ? { global: globalOptions } : {}),
    }
  );
}

