import { expect, test } from "@playwright/test";
import { randomUUID } from "node:crypto";
import { login, password } from "./auth-journey";
import { call, containerBaseUrl, loginWithOtp } from "./assessment-setup";
import { provisionAuditor, provisionOrganisationCreator } from "./organisation-setup";

type AuditRecord = { eventType: string; category: string; targetId: string; organisationId?: string;
  metadata: Record<string, string> };

// Roadmap 89, FR-156/157 (CHG-055): a real action in the app becomes an audit record from its Kafka
// fact. Reading needs AUDIT:VIEW through the Gateway and the narrow browser GET proxy.
test("a real organisation action is audited, readable only with AUDIT:VIEW", async ({ page }) => {
  const gateway = containerBaseUrl("education-platform-gateway", 8080);
  const creator = await provisionOrganisationCreator();
  await login(page, creator);
  const headers = { Origin: new URL(page.url()).origin };
  const name = `Audited School ${randomUUID().slice(0, 6)}`;
  const created = await page.request.post("/api/platform/organisations", { headers,
    data: { name, organisationType: "SCHOOL" } });
  expect(created.status()).toBe(201);
  const organisationId = (await created.json()).organisationId as string;

  const auditor = await loginWithOtp(gateway, await provisionAuditor(), password);
  const route = `/api/v1/audit/events?organisationId=${organisationId}`;
  await expect.poll(async () => (await call<AuditRecord[]>(gateway, route, { token: auditor }))
    .map(item => item.eventType), { timeout: 60000, intervals: [2000] }).toContain("OrganisationCreated");
  const records = await call<AuditRecord[]>(gateway, route, { token: auditor });
  const record = records.find(item => item.eventType === "OrganisationCreated")!;
  expect(record).toMatchObject({ category: "ORGANISATION", targetId: organisationId, organisationId });
  expect(JSON.stringify(records)).not.toContain(name);

  // An organisation creator is not an auditor, including through the browser proxy.
  const notAuditor = await loginWithOtp(gateway, creator, password);
  await expect(call(gateway, route, { token: notAuditor })).rejects.toThrow("403");
  await expect(call(gateway, "/api/v1/audit/events")).rejects.toThrow("401");
  expect((await page.request.get(`/api/platform/audit/events?organisationId=${organisationId}`)).status()).toBe(403);
  expect((await page.request.post("/api/platform/audit/events", { headers, data: {} })).status()).toBe(404);
});
