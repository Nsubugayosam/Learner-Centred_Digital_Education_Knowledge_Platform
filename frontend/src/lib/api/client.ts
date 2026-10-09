export class ApiError extends Error {
  constructor(public status: number, message: string) { super(message); }
}

let refreshInFlight: Promise<unknown> | null = null;

export async function api<T>(path: string, method = "GET", body?: unknown, retry = true): Promise<T> {
  const response = await fetch(`/api/platform/${path}`, {
    method, credentials: "same-origin", cache: "no-store",
    headers: { "Content-Type": "application/json" },
    body: body === undefined ? undefined : JSON.stringify(body),
  });
  if (response.status === 401 && retry) {
    try {
      refreshInFlight ??= authenticate("refresh").finally(() => { refreshInFlight = null; });
      await refreshInFlight;
      return api<T>(path, method, body, false);
    } catch { throw new ApiError(401, "Sign in to continue your learning."); }
  }
  if (response.status === 204) return undefined as T;
  const data = await response.json().catch(() => ({}));
  if (!response.ok) throw new ApiError(response.status,
    response.status === 401 ? "Sign in to continue your learning." : data.message ?? "The request could not be completed.");
  return data as T;
}

export async function authenticate(action: string, body: unknown = {}) {
  const response = await fetch(`/api/auth/${action}`, { method: "POST", credentials: "same-origin",
    headers: { "Content-Type": "application/json" }, body: JSON.stringify(body) });
  const data = await response.json();
  if (!response.ok) throw new ApiError(response.status, data.message ?? "Please check your details and try again.");
  return data as { sessionId?: string; userId?: string; message?: string; forcePasswordChange?: boolean };
}
