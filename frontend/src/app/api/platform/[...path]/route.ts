import { NextRequest, NextResponse } from "next/server";
import { accessCookie, gatewayUrl, jsonError, sameOrigin, traceHeaders } from "@/lib/server/gateway";

async function forward(request: NextRequest, context: { params: Promise<{ path: string[] }> }) {
  const { path } = await context.params;
  if (path.some(segment => !/^[a-zA-Z0-9_-]+$/.test(segment))) return jsonError("Invalid API path.", 400);
  const route = path.join("/");
  const allowed = /^learners\/me(?:\/preferences)?$/.test(route)
    // Platform administration: narrow route/method allowlist; Authentication enforces authority.
    || (request.method === "GET" && (route === "auth/me/access"
      || route === "users/stats" || route === "users/search"
      || route === "audit/events"
      || /^organisations\/memberships\/by-user\/[0-9a-fA-F-]{36}$/.test(route)
      || route === "roles" || route === "permissions" || route === "auth/role-permissions"
      || /^auth\/user-roles\/user\/[0-9a-fA-F-]{36}$/.test(route)
      || /^users\/[0-9a-fA-F-]{36}$/.test(route)
      || /^users\/[0-9a-fA-F-]{36}\/login-history$/.test(route)
      || /^users\/[0-9a-fA-F-]{36}\/effective-permissions$/.test(route)))
    || (request.method === "POST" && (route === "users" || route === "roles" || route === "auth/user-roles"
      || /^users\/[0-9a-fA-F-]{36}\/status$/.test(route)
      || /^roles\/[0-9a-fA-F-]{36}\/status$/.test(route)))
    || (request.method === "PUT" && (/^roles\/[0-9a-fA-F-]{36}$/.test(route)
      || /^users\/[0-9a-fA-F-]{36}$/.test(route)))
    || (request.method === "DELETE" && (/^auth\/user-roles\/[0-9a-fA-F-]{36}$/.test(route)
      || /^roles\/[0-9a-fA-F-]{36}$/.test(route)))
    || (["GET", "POST"].includes(request.method) && route === "learning/goals")
    || (["GET", "POST"].includes(request.method) && route === "learning/activities")
    // An educator's own assignments (CHG-047); LEARNING:ASSIGN and scope are enforced by the service.
    || (request.method === "GET" && route === "learning/activities/assigned")
    || (["GET", "PATCH"].includes(request.method) && /^learning\/activities\/[0-9a-fA-F-]{36}$/.test(route))
    || (request.method === "GET" && /^learning\/(practice-sets|practice-attempts(?:\/[0-9a-fA-F-]{36})?)$/.test(route))
    || (["GET", "POST"].includes(request.method) && route === "learning/revision")
    || (request.method === "POST" && /^learning\/practice-sets\/[0-9a-fA-F-]{36}\/attempts$/.test(route))
    || (request.method === "POST" && /^learning\/practice-attempts\/[0-9a-fA-F-]{36}\/(responses|complete)$/.test(route))
    || (request.method === "POST" && /^learning\/revision\/[0-9a-fA-F-]{36}\/complete$/.test(route))
    || (request.method === "GET" && /^curriculum\/(subjects|concepts|frameworks)(\/|$)/.test(route))
    || /^library\/(resources|bookmarks|highlights|annotations)(\/|$)/.test(route)
    // Learner-facing OPEN assessment attempts only (ADR 0003) — authoring routes
    // (assessments/questions, question-banks, item assembly, publish) are deliberately
    // excluded: no authoring UI exists yet, and this proxy must not widen their exposure.
    || (request.method === "GET" && route === "assessments/published")
    || (request.method === "POST" && /^assessments\/[0-9a-fA-F-]{36}\/attempts$/.test(route))
    || (request.method === "GET" && /^assessments\/attempts(?:\/[0-9a-fA-F-]{36})?$/.test(route))
    || (request.method === "POST" && /^assessments\/attempts\/[0-9a-fA-F-]{36}\/(responses|submit)$/.test(route))
    // Learner Progress is read-only from the browser — writes only ever happen via the
    // service's own Kafka consumer, never a learner-facing POST (AGENTS.md §16/§40).
    || (request.method === "GET" && route === "progress/evidence")
    || (request.method === "GET" && route === "progress/concepts")
    || (request.method === "GET" && /^progress\/concepts\/[0-9a-fA-F-]{36}(\/history)?$/.test(route))
    || (request.method === "GET" && route === "progress/recommendations")
    // Tutor's scoped view of a learner's progress (CHG-041); scope is enforced by the service.
    || (request.method === "GET" && /^progress\/learners\/[0-9a-fA-F-]{36}\/concepts$/.test(route))
    // Organisations and memberships (CHG-044); membership and admin checks are in the service.
    || (["GET", "POST"].includes(request.method) && route === "organisations")
    || (request.method === "GET" && /^organisations\/[0-9a-fA-F-]{36}$/.test(route))
    || (["GET", "POST"].includes(request.method) && /^organisations\/[0-9a-fA-F-]{36}\/memberships$/.test(route))
    || (["GET", "PATCH"].includes(request.method) && /^organisations\/[0-9a-fA-F-]{36}\/memberships\/[0-9a-fA-F-]{36}$/.test(route))
    || (request.method === "POST" && /^organisations\/[0-9a-fA-F-]{36}\/memberships\/[0-9a-fA-F-]{36}\/end$/.test(route))
    // School structure and programmes (CHG-046, CHG-048, CHG-052); checks are in the service.
    || (["GET", "POST"].includes(request.method) && /^organisations\/[0-9a-fA-F-]{36}\/(classes|enrolments|educator-assignments|academic-years|streams|subject-offerings|programmes|cohorts|cohort-enrolments|cohort-assignments)$/.test(route))
    // A user's own notifications (CHG-054); ownership is enforced by notification-service.
    || (request.method === "GET" && (route === "notifications" || route === "notifications/preferences"))
    || (request.method === "PATCH" && (route === "notifications/preferences" || /^notifications\/[0-9a-fA-F-]{36}$/.test(route)))
    // Own summary and organisation aggregates (CHG-058); scope is enforced by analytics-service.
    || (request.method === "GET" && /^analytics\/(learners|organisations)\/[0-9a-fA-F-]{36}$/.test(route))
    // Virtual Laboratory (CHG-061, CHG-071); publication state, ownership and permissions are in the service.
    || (request.method === "GET" && /^laboratory\/(experiments|attempts|governance\/versions)$/.test(route))
    || (request.method === "GET" && /^laboratory\/(experiments|attempts)\/[0-9a-fA-F-]{36}$/.test(route))
    || (request.method === "POST" && /^laboratory\/experiments\/[0-9a-fA-F-]{36}\/attempts$/.test(route))
    || (request.method === "POST" && /^laboratory\/attempts\/[0-9a-fA-F-]{36}\/(actions|measurements|observations|notebook|complete|explain)$/.test(route))
    || (request.method === "POST" && /^laboratory\/governance\/versions\/[0-9a-fA-F-]{36}\/(transitions|attempts)$/.test(route))
    // Coaching relationships (CHG-040): party checks are enforced by organisation-service.
    || (["GET", "POST"].includes(request.method) && route === "organisations/coach-relationships")
    || (["GET", "PATCH"].includes(request.method) && /^organisations\/coach-relationships\/[0-9a-fA-F-]{36}$/.test(route))
    || (request.method === "POST" && /^organisations\/coach-relationships\/[0-9a-fA-F-]{36}\/end$/.test(route))
    // Explain only — the admin reindex route stays out of this proxy entirely, exactly like
    // the excluded assessment-authoring routes above (no UI exists or should exist for it).
    || (request.method === "POST" && (route === "ai/explain" || route === "ai/hint" || route === "ai/analyse-explanation" || route === "ai/guided-reasoning" || route === "ai/generate-practice"));
  if (!allowed) return jsonError("API path is not available.", 404);
  if (request.method !== "GET" && !sameOrigin(request)) return jsonError("This request must come from this site.", 403);
  const token = request.cookies.get(accessCookie)?.value;
  const headers: Record<string, string> = { "Content-Type": "application/json", ...traceHeaders(request) };
  if (token) headers.Authorization = `Bearer ${token}`;
  const body = request.method === "GET" ? undefined : await request.text();
  if (body && body.length > 64000) return jsonError("Request is too large.", 413);
  try {
    const response = await fetch(`${gatewayUrl}/api/v1/${route}${request.nextUrl.search}`, {
      method: request.method, headers, body, cache: "no-store",
      // AI answers come from a model and can take tens of seconds; the Gateway (110 s) and
      // ai-service (shorter) time out first, so this outer limit only catches a hung connection.
      signal: AbortSignal.timeout(route.startsWith("ai/") || route.endsWith("/explain")
        ? 115000 : 20000),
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
