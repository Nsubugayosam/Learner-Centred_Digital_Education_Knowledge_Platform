import { NextRequest, NextResponse } from "next/server";
import { accessCookie, gatewayUrl, jsonError, sameOrigin, traceHeaders } from "@/lib/server/gateway";

async function forward(request: NextRequest, context: { params: Promise<{ path: string[] }> }) {
  const { path } = await context.params;
  if (path.some(segment => !/^[a-zA-Z0-9_-]+$/.test(segment))) return jsonError("Invalid API path.", 400);
  const route = path.join("/");
  const allowed = /^learners\/me(?:\/preferences)?$/.test(route)
    || (["GET", "POST"].includes(request.method) && route === "learning/goals")
    || (request.method === "GET" && /^curriculum\/(subjects|concepts|frameworks)(\/|$)/.test(route))
    || /^library\/(resources|bookmarks|highlights|annotations)(\/|$)/.test(route);
  if (!allowed) return jsonError("API path is not available.", 404);
  if (request.method !== "GET" && !sameOrigin(request)) return jsonError("This request must come from this site.", 403);
  const token = request.cookies.get(accessCookie)?.value;
  const headers: Record<string, string> = { "Content-Type": "application/json", ...traceHeaders(request) };
  if (token) headers.Authorization = `Bearer ${token}`;
  const body = request.method === "GET" ? undefined : await request.text();
  if (body && body.length > 64000) return jsonError("Request is too large.", 413);
  try {
    const response = await fetch(`${gatewayUrl}/api/v1/${route}${request.nextUrl.search}`, {
      method: request.method, headers, body, cache: "no-store", signal: AbortSignal.timeout(20000),
    });
    return new NextResponse(response.status === 204 ? null : await response.text(), {
      status: response.status, headers: { "Content-Type": "application/json", "Cache-Control": "no-store",
        "X-Correlation-ID": headers["X-Correlation-ID"], traceparent: headers.traceparent,
        ...(response.headers.has("Retry-After") ? { "Retry-After": response.headers.get("Retry-After")! } : {}) },
    });
  } catch { return jsonError("The learning service is temporarily unavailable. Please try again.", 503); }
}
export const GET = forward;
export const POST = forward;
export const PUT = forward;
export const PATCH = forward;
export const DELETE = forward;
