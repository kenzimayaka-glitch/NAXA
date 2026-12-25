"use client";

/**
 * navigator.onLine only reports the network interface state. It does not prove
 * that NAXA and its authentication backend are reachable (e.g. Wi-Fi without Internet).
 */
export async function isNaxaBackendReachable(timeoutMs = 3000): Promise<boolean> {
  if (typeof window === "undefined" || !navigator.onLine) return false;
  const controller = new AbortController();
  const timeout = window.setTimeout(() => controller.abort(), timeoutMs);
  try {
    const response = await fetch("/api/health?check=auth", {
      method: "GET",
      cache: "no-store",
      headers: { Accept: "application/json" },
      signal: controller.signal,
    });
    if (!response.ok || response.redirected) return false;
    const result = await response.json();
    return result?.ok === true && result.service === "naxa" && result.auth === true;
  } catch {
    return false;
  } finally {
    window.clearTimeout(timeout);
  }
}
