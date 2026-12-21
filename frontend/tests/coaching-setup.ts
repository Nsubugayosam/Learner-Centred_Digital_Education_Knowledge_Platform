import { execFileSync } from "node:child_process";
import { randomUUID } from "node:crypto";
import { password } from "./auth-journey";
import { call, containerBaseUrl, loginWithOtp, selectedContainer } from "./assessment-setup";

// Test-only arrangement, never application code: there is no admin UI for authorities, so the
// tutor capability (COACHING:CREATE) is granted through the real Authentication admin API,
// mirroring the documented workflow (permission -> role -> assign), exactly as for ASSESSMENT:CREATE.
type Permission = { id: string; resource: string; action: string };
type Role = { id: string; roleName: string };

async function coachingRoleId(base: string, adminToken: string): Promise<string> {
  const permissions = await call<Permission[]>(base, "/api/v1/permissions", { token: adminToken });
  const permission = permissions.find(item => item.resource === "COACHING" && item.action === "CREATE")
    ?? await call<Permission>(base, "/api/v1/permissions", { token: adminToken,
      body: { resource: "COACHING", action: "CREATE", description: "Propose coaching relationships" } });
  const roles = await call<Role[]>(base, "/api/v1/roles", { token: adminToken });
  const existing = roles.find(item => item.roleName === "TUTOR_E2E");
  if (existing) return existing.id;
  return (await call<Role>(base, "/api/v1/roles", { token: adminToken,
    body: { roleName: "TUTOR_E2E", description: "Playwright E2E tutor role", status: "ACTIVE",
      permissionIds: [permission.id] } })).id;
}

// Security doc 13-14 and 156: an educator acts on a learner only with a permission AND a
// relationship. This role carries the two permissions educators use (scoped progress, assigning
// learning); the relationship always comes separately from Organisation.
async function educatorRoleId(base: string, adminToken: string): Promise<string> {
  const permissions = await call<Permission[]>(base, "/api/v1/permissions", { token: adminToken });
  const ids: string[] = [];
  for (const [resource, action, description] of [["PROGRESS", "VIEW", "View scoped learner progress"],
    ["LEARNING", "ASSIGN", "Assign learning within a relationship"]]) {
    ids.push((permissions.find(item => item.resource === resource && item.action === action)
      ?? await call<Permission>(base, "/api/v1/permissions", { token: adminToken,
        body: { resource, action, description } })).id);
  }
  const roles = await call<Role[]>(base, "/api/v1/roles", { token: adminToken });
  return roles.find(item => item.roleName === "EDUCATOR_E2E")?.id
    ?? (await call<Role>(base, "/api/v1/roles", { token: adminToken,
      body: { roleName: "EDUCATOR_E2E", description: "Playwright E2E educator role", status: "ACTIVE",
        permissionIds: ids } })).id;
}

/** Grants an existing account the educator permissions. Its next sign-in carries them. */
export async function grantEducatorPermissions(userId: string): Promise<void> {
  const base = containerBaseUrl("education-platform-gateway", 8080);
  const adminToken = await loginWithOtp(base, "super.admin1@example.com", "Password123!");
  await call(containerBaseUrl("education-platform-auth", 8081), "/api/v1/auth/user-roles",
    { token: adminToken, body: { userId, roleId: await educatorRoleId(base, adminToken) } });
}

/** Creates one tutor account (sign-in password shared with the UI helpers) holding COACHING:CREATE
 *  and the educator permissions. */
export async function provisionTutor(): Promise<string> {
  const base = containerBaseUrl("education-platform-gateway", 8080);
  const adminToken = await loginWithOtp(base, "super.admin1@example.com", "Password123!");
  const roleId = await coachingRoleId(base, adminToken);
  const email = `tutor-${randomUUID()}@example.test`;
  const signup = await call<{ id: string }>(base, "/api/v1/auth/public/signup", { body: {
    firstName: "Maths", lastName: "Tutor", email, mobileNumber: `+2567${Date.now().toString().slice(-8)}`,
    password, confirmPassword: password } });
  await call(containerBaseUrl("education-platform-auth", 8081), "/api/v1/auth/user-roles",
    { token: adminToken, body: { userId: signup.id, roleId } });
  await call(containerBaseUrl("education-platform-auth", 8081), "/api/v1/auth/user-roles",
    { token: adminToken, body: { userId: signup.id, roleId: await educatorRoleId(base, adminToken) } });
  return email;
}

/** Publishes a real concept under a subject with a disposable, explicitly authorized author.
 *  A fresh-stack SUPER_ADMIN manages grants but does not itself hold CURRICULUM:CREATE. */
export async function publishConcept(subjectId: string, name: string): Promise<string> {
  const base = containerBaseUrl("education-platform-gateway", 8080);
  const adminToken = await loginWithOtp(base, "super.admin1@example.com", "Password123!");
  const permissions = await call<Permission[]>(base, "/api/v1/permissions", { token: adminToken });
  const permission = permissions.find(item => item.resource === "CURRICULUM" && item.action === "CREATE")
    ?? await call<Permission>(base, "/api/v1/permissions", { token: adminToken,
      body: { resource: "CURRICULUM", action: "CREATE", description: "Author curriculum concepts" } });
  const roles = await call<Role[]>(base, "/api/v1/roles", { token: adminToken });
  const roleId = roles.find(item => item.roleName === "CURRICULUM_AUTHOR_E2E")?.id
    ?? (await call<Role>(base, "/api/v1/roles", { token: adminToken,
      body: { roleName: "CURRICULUM_AUTHOR_E2E", description: "Playwright concept author",
        status: "ACTIVE", permissionIds: [permission.id] } })).id;
  const email = `curriculum-author-${randomUUID()}@example.test`;
  const created = await call<{ id: string }>(base, "/api/v1/auth/public/signup", { body: {
    firstName: "Curriculum", lastName: "Author", email,
    mobileNumber: `+2567${Date.now().toString().slice(-8)}`,
    password, confirmPassword: password } });
  await call(containerBaseUrl("education-platform-auth", 8081), "/api/v1/auth/user-roles",
    { token: adminToken, body: { userId: created.id, roleId } });
  const authorToken = await loginWithOtp(base, email, password);
  const concept = await call<{ id: string }>(base, "/api/v1/curriculum/concepts", { token: authorToken,
    body: { subjectId, name, description: "Created by the scoped-progress end-to-end test" } });
  await call(base, `/api/v1/curriculum/concepts/${concept.id}/publish`, { token: authorToken, body: {} });
  return concept.id;
}

/** Test-only arrangement mirroring learning-service's documented dev seeding (db/demo): practice
 *  content is Learning-owned curated data with no authoring API yet (CHG-017), so a one-item
 *  practice set for the new concept is inserted directly. Everything the learner then does with
 *  it (attempt, answer, completion, PracticeCompleted, evidence, progress) is the real pipeline. */
export function seedPracticeSet(conceptId: string): string {
  const setId = randomUUID();
  const sql = `INSERT INTO learning_schema.practice_sets(practice_set_id,title,concept_id,version,status) VALUES ('${setId}','Scoped progress set','${conceptId}',1,'PUBLISHED');`
    + ` INSERT INTO learning_schema.practice_items(practice_item_id,practice_set_id,position,prompt,hint,expected_answer,explanation) VALUES ('${randomUUID()}','${setId}',1,'What is 8 + 9?','Add them.',17,'8 + 9 = 17.');`;
  execFileSync("docker", ["exec", selectedContainer("education-platform-postgres"), "psql", "-U", "postgres", "-d",
    "education_platform_db", "-v", "ON_ERROR_STOP=1", "-c", sql], { windowsHide: true });
  return setId;
}

/** Test cleanup: archive (never delete; attempts reference it) so the shared catalogue that other
 *  specs read is left exactly as it was found. */
export function archivePracticeSet(setId: string): void {
  execFileSync("docker", ["exec", selectedContainer("education-platform-postgres"), "psql", "-U", "postgres", "-d",
    "education_platform_db", "-v", "ON_ERROR_STOP=1", "-c",
    `UPDATE learning_schema.practice_sets SET status='ARCHIVED' WHERE practice_set_id='${setId}'`],
    { windowsHide: true });
}

/** Runs Knowledge's explicit publication-fact backfill (CURRICULUM:BACKFILL, an authority held by
 *  no standing role) through the real admin API with a dedicated operator account, repeating until
 *  it reports nothing left. Returns the total number of facts emitted. */
export async function backfillPublicationFacts(): Promise<number> {
  const base = containerBaseUrl("education-platform-gateway", 8080);
  const adminToken = await loginWithOtp(base, "super.admin1@example.com", "Password123!");
  const permissions = await call<Permission[]>(base, "/api/v1/permissions", { token: adminToken });
  const permission = permissions.find(item => item.resource === "CURRICULUM" && item.action === "BACKFILL")
    ?? await call<Permission>(base, "/api/v1/permissions", { token: adminToken,
      body: { resource: "CURRICULUM", action: "BACKFILL", description: "Backfill publication facts" } });
  const roles = await call<Role[]>(base, "/api/v1/roles", { token: adminToken });
  const roleId = roles.find(item => item.roleName === "PUBLICATION_BACKFILL_E2E")?.id
    ?? (await call<Role>(base, "/api/v1/roles", { token: adminToken,
      body: { roleName: "PUBLICATION_BACKFILL_E2E", description: "Playwright E2E operator role",
        status: "ACTIVE", permissionIds: [permission.id] } })).id;
  const email = `operator-${randomUUID()}@example.test`;
  const signup = await call<{ id: string }>(base, "/api/v1/auth/public/signup", { body: {
    firstName: "Content", lastName: "Operator", email, mobileNumber: `+2567${Date.now().toString().slice(-8)}`,
    password, confirmPassword: password } });
  await call(containerBaseUrl("education-platform-auth", 8081), "/api/v1/auth/user-roles",
    { token: adminToken, body: { userId: signup.id, roleId } });
  const operatorToken = await loginWithOtp(base, email, password);
  let total = 0;
  for (let round = 0; round < 10; round++) {
    const { emitted } = await call<{ emitted: number }>(base,
      "/api/v1/curriculum/admin/backfill-publication-facts", { token: operatorToken, method: "POST", body: {} });
    total += emitted;
    if (emitted === 0) return total;
  }
  throw new Error("Backfill did not converge in 10 rounds");
}

/** Test-only arrangement mirroring Knowledge's documented dev seeding (db/demo/starter-catalogue):
 *  there is no subject-authoring API, so a second PUBLISHED subject under the starter framework is
 *  inserted directly. Concepts under it are then created and published through the real API. */
export function seedSubject(name: string): string {
  const id = randomUUID();
  const sql = `INSERT INTO knowledge_schema.subjects (id,curriculum_id,level_id,name,code,status,created_at,updated_at) VALUES ('${id}','10000000-0000-0000-0000-000000000001','10000000-0000-0000-0000-000000000002','${name}','E2E-${id.slice(0, 8)}','PUBLISHED',now(),now());`;
  execFileSync("docker", ["exec", selectedContainer("education-platform-postgres"), "psql", "-U", "postgres", "-d",
    "education_platform_db", "-v", "ON_ERROR_STOP=1", "-c", sql], { windowsHide: true });
  return id;
}

/** Test cleanup: archive the seeded subject so the shared catalogue is left as it was found. */
export function archiveSubject(id: string): void {
  execFileSync("docker", ["exec", selectedContainer("education-platform-postgres"), "psql", "-U", "postgres", "-d",
    "education_platform_db", "-v", "ON_ERROR_STOP=1", "-c",
    `UPDATE knowledge_schema.subjects SET status='ARCHIVED', updated_at=now() WHERE id='${id}'`],
    { windowsHide: true });
}
