import { NextRequest, NextResponse } from "next/server";
import { accessCookie, cookieOptions, gatewayUrl, jsonError, refreshCookie, sameOrigin, traceHeaders } from "@/lib/server/gateway";

export async function POST(request: NextRequest, context: { params: Promise<{ action: string }> }) {
  if (!sameOrigin(request)) return jsonError("This request must come from this site.", 403);
  const { action } = await context.params;
  const routes: Record<string, string> = {
    login: "login", signup: "public/signup", "verify-otp": "verify-otp", logout: "logout", refresh: "refresh",
    "send-forgot-password-code": "send-forgot-password-code",
    "verify-forgot-password-code": "verify-forgot-password-code",
    "reset-password": "reset-password",
  };
  if (!routes[action]) return jsonError("Unknown action.", 404);
  let body: string;
  try {
    body = action === "logout" || action === "refresh"
      ? JSON.stringify({ refreshToken: request.cookies.get(refreshCookie)?.value ?? "" })
      : await request.text();
    if (body.length > 16000) return jsonError("Request is too large.", 413);
    JSON.parse(body);
  } catch { return jsonError("A valid request is required.", 400); }
  try {
    const response = await fetch(`${gatewayUrl}/api/v1/auth/${routes[action]}`, {
      method: "POST", headers: { "Content-Type": "application/json", ...traceHeaders(request) },
      body, cache: "no-store", signal: AbortSignal.timeout(20000),
    });
    const data = await response.json();
    const { token, refreshToken, ...safe } = data;
    const result = NextResponse.json(safe, { status: response.status, headers: { "Cache-Control": "no-store" } });
    if (response.ok && token && refreshToken) {
      result.cookies.set(accessCookie, token, { ...cookieOptions, maxAge: Math.floor(data.expiresInMs / 1000) });
      result.cookies.set(refreshCookie, refreshToken, { ...cookieOptions, maxAge: 7 * 24 * 3600 });
    }
    if (action === "logout") {
      result.cookies.set(accessCookie, "", { ...cookieOptions, maxAge: 0 });
      result.cookies.set(refreshCookie, "", { ...cookieOptions, maxAge: 0 });
    }
    return result;
  } catch { return jsonError("Sign-in is temporarily unavailable. Please try again.", 503); }
}
