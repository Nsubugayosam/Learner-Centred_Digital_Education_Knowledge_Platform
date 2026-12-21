import { randomBytes } from "node:crypto";
import { NextRequest, NextResponse } from "next/server";

export const gatewayUrl = process.env.GATEWAY_URL ?? "http://127.0.0.1:8080";
export const accessCookie = "education_access";
export const refreshCookie = "education_refresh";

export function sameOrigin(request: NextRequest): boolean {
  const origin = request.headers.get("origin");
  if (!origin) return false;
  // Standalone Next.js uses its internal bind address in nextUrl behind a container proxy.
  // Compare with the explicit browser-facing origin in deployments, never forwarded headers.
  const expected = process.env.PUBLIC_ORIGIN ?? request.nextUrl.origin;
  if (origin === expected) return true;
  if (expected.startsWith("http://127.0.0.1:") || expected.startsWith("http://localhost:")) {
    const alt = expected.startsWith("http://127.0.0.1:")
      ? expected.replace("http://127.0.0.1:", "http://localhost:")
      : expected.replace("http://localhost:", "http://127.0.0.1:");
    return origin === alt;
  }
  return false;
}

export function traceHeaders(request: NextRequest): Record<string, string> {
  const incoming = request.headers.get("traceparent") ?? "";
  return {
    traceparent: /^00-[a-f0-9]{32}-[a-f0-9]{16}-0[01]$/.test(incoming)
      ? incoming : `00-${randomBytes(16).toString("hex")}-${randomBytes(8).toString("hex")}-01`,
    "X-Correlation-ID": randomBytes(16).toString("hex"),
  };
}

export function jsonError(message: string, status: number) {
  return NextResponse.json({ message }, { status, headers: { "Cache-Control": "no-store" } });
}

export const cookieOptions = {
  httpOnly: true,
  sameSite: "lax" as const,
  secure: process.env.NODE_ENV === "production" && process.env.SESSION_COOKIE_SECURE !== "false",
  path: "/",
};
