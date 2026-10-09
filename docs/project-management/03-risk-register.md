# RISK REGISTER

## Learner-Centred Digital Education and Knowledge Platform

**Last Updated:** 2026-10-09
**Updated By:** Phase 1 vulnerability review and artifact-integrity evidence

---

## Risk Status Values

```text
OPEN
MITIGATING
ACCEPTED
RESOLVED
MATERIALISED
```

---

## Initial Platform Risks

| ID | Risk | Category | Status |
|---|---|---|---|
| RISK-001 | Platform drifts toward school-centric architecture | ARCHITECTURE | OPEN |
| RISK-002 | Excessive microservice creation increases complexity | ARCHITECTURE | OPEN |
| RISK-003 | Cross-schema database access creates coupling | DATA | OPEN |
| RISK-004 | Backend services introduce synchronous REST chains | ARCHITECTURE | OPEN |
| RISK-005 | AI produces insufficiently grounded educational answers | AI | OPEN |
| RISK-006 | Learner privacy leaks across educational contexts | PRIVACY | OPEN |
| RISK-007 | Kafka consumer lag causes stale access relationships | PERFORMANCE | OPEN |
| RISK-008 | Existing reusable infrastructure contains assumptions from prior projects | INFRASTRUCTURE | **RESOLVED** (CHG-001) |
| RISK-009 | Virtual Laboratory scientific models contain incorrect behaviour | SCIENTIFIC | OPEN (deferred — Phase 8) |
| RISK-010 | Commercial work distracts from solving the educational problem | SCOPE | OPEN |

---

## Risks Discovered During Phase 0

### RISK-008 — Prior-Project Assumptions in Reused Infrastructure (MATERIALISED)

**Date Identified:** 2026-10-02
**Affected Phase:** Phase 0
**Affected Components:** `docker-compose.yml`, `infra/kafka/topics.conf`, `authentication-service` demo data

**Description:**
The reused `api-gateway`, `authentication-service`, `discovery-service` and infrastructure baseline were built for a prior, unrelated project (a church cell-group management system, referred to in code comments as "Home Cell"). Concrete evidence:

```text
docker-compose.yml
  container_name: homecell-postgres / homecell-kafka / homecell-discovery / homecell-auth / homecell-gateway
  POSTGRES_DB: church_cell_db

infra/kafka/topics.conf
  church.identity.events
  church.notification.events
  (header comment references future "Cell, Membership, Matching" services)

authentication-service DemoDataInitializer.java
  demo roles: CELL_LEADER, MEMBER

api-gateway AuthenticationServiceClient.java (comment)
  references "configuration-service in Home Cell's architecture"
```

The Java package namespace (`com.nilechainlabs.*`) and the service boundaries (Gateway / Discovery / Authentication) are themselves domain-neutral and reusable as-is — only the naming artifacts above are prior-project-specific.

**Probability:** Certain (already present)
**Impact:** Medium — cosmetic/naming only, but violates documented conventions (`education_platform_db`, `education.<domain>.events` per AGENTS.md §24, §31) and could confuse future contributors about the platform's identity and domain.
**Severity:** Medium

**Mitigation:** Renamed the identified artifacts to platform-correct names (**CHG-001**, approved and executed 2026-10-02). Full `mvn test` regression across all 3 services passed post-rename (44/44 for authentication-service, all green for api-gateway and discovery-service).

**Owner:** Implementation agent / repository maintainer
**Status:** RESOLVED (CHG-001 implemented; see `docs/project-management/02-phase-notes/phase-00-foundation-alignment.md` for full detail)

---

### RISK-011 — Observability Stack Mismatch (OpenTelemetry/Jaeger vs. Micrometer/Brave/Zipkin)

**Date Identified:** 2026-10-02
**Category:** ARCHITECTURE / INFRASTRUCTURE
**Affected Phase:** Phase 0
**Affected Components:** `api-gateway`, `authentication-service`, `discovery-service` (all three depend on `micrometer-tracing-bridge-brave`, `zipkin-reporter-brave`, `micrometer-registry-prometheus`)

**Description:**
AGENTS.md §44 and `docs/platform/14-observability-monitoring-audit.md` mandate OpenTelemetry + Jaeger for distributed tracing. The existing reused services instead ship with Micrometer Tracing (Brave bridge) + Zipkin reporter + Prometheus metrics. No OpenTelemetry SDK/exporter or Jaeger integration exists anywhere in the three services, and no `docker-compose.yml` service runs Jaeger.

**Probability:** Certain (already present)
**Impact:** Medium — tracing works today (Zipkin-compatible), but does not satisfy the documented architecture, and Phase 0 cannot be marked `VERIFIED` per its own completion criteria ("Jaeger displays traces") until this is resolved one way or another.
**Severity:** Medium

**Mitigation:** Maintainer chose **Option A** (2026-10-02) — migrated all three services to `micrometer-tracing-bridge-otel` + `opentelemetry-exporter-otlp`, added a Jaeger container (`jaegertracing/all-in-one:1.62.0`, OTLP-native) to `docker-compose.yml`. Micrometer + Prometheus retained for metrics. Tracked as **CHG-002**, implemented. See the Phase 0 phase note for the executed (not assumed) trace-reaches-Jaeger verification result.

**Owner:** Repository maintainer (architectural decision required)
**Status:** RESOLVED (CHG-002 implemented)

---

### RISK-012 — No CI/CD or Automated Quality Gates Present

**Date Identified:** 2026-10-02
**Category:** INFRASTRUCTURE / SCHEDULE
**Affected Components:** Whole repository

**Description:**
No `.github/workflows/` (or other CI) directory exists. No linting plugin (Checkstyle/Spotless/PMD) is configured in any `pom.xml`. No Grype/Trivy dependency-scanning configuration exists. No Playwright/Chromium test project exists anywhere in the repository. AGENTS.md §47–53 and §94 require these as part of Phase 0.

**Probability:** Certain (already present)
**Impact:** Medium — does not block functional development, but means no automated enforcement of linting, dependency vulnerability review, or browser-journey regression exists yet.
**Severity:** Medium

**Mitigation:** Established during Phase 0 completion:
- Linting: added `maven-checkstyle-plugin` (Google ruleset) to all 3 services' `pom.xml`, bound to `mvn verify`, report-only (`failOnViolation=false`) so it doesn't break the existing build on a pre-existing codebase. **Done** — real violation counts recorded (see table below); tightening to fail-on-violation is a deliberate follow-up, not done blindly.
- Grype: confirmed runnable via `docker run --rm -v /var/run/docker.sock:/var/run/docker.sock anchore/grype:latest <image>` (no local install needed — Grype itself is not installed as a binary in this environment, but the Docker-image route works). **Real scans run** against all 3 built service images — see table below.
- CI: added `.github/workflows/ci.yml` — a `build-and-test` job (matrix over the 3 services: `mvn verify` + `mvn dependency:tree`) and an `image-scan` job (`docker build` + Grype scan, report-only via `continue-on-error`). **Done**, scoped to validating existing services only, no future-phase behaviour invented.
- NVD/CVE review process: documented below. **Done.**
- Playwright + Chromium: scaffold a test project once there is a frontend/API surface worth testing (realistically, this becomes meaningful starting Phase 1). **Deferred, correctly** — no frontend exists yet.
- `mvn test` and `mvn dependency:tree` confirmed **working** as repeatable commands for all 3 services.

**Checkstyle violation counts (Google ruleset, report-only):**

| Service | Violations |
|---|---|
| discovery-service | 58 |
| api-gateway | 821 |
| authentication-service | 3094 |

All three services' test suites still pass in full with Checkstyle added (`mvn verify` exit 0 for all three; authentication-service remains 44/44). High counts are expected for an existing codebase evaluated against a ruleset it wasn't written against (mostly Javadoc/formatting-style rules) — not evidence of functional defects. Reducing these is tracked as follow-up work, not done reflexively in this pass to avoid an unplanned mass-reformatting diff.

**Grype scan results (real, executed against the actual built images, BEFORE the tomcat-version fix below):**

| Service | Image size | Critical | High | Medium | Low | Unknown | Total |
|---|---|---|---|---|---|---|---|
| discovery-service | 422MB | 4 | 9 | 62 | 24 | 1 | 100 |
| api-gateway | 422MB | 11 | 75 | 95 | 26 | 1 | 208 |
| authentication-service | 516MB | 17 | 76 | 86 | 29 | 1 | 209 |

**One finding triaged and fixed immediately, not just logged** (per the NVD/CVE process below, step 3 — "if a newer patch version resolves it with no breaking change, prefer upgrading"):

`tomcat-embed-core` 10.1.34 → `GHSA-83qj-6fr2-vhqg` — **Critical, EPSS 99.9% (99th percentile), CISA KEV-listed (actively exploited in the wild)**, found in authentication-service (the service that mints every platform JWT). Fixed by overriding Spring Boot 3.4.2's managed `tomcat.version` property to `10.1.35` (the exact version the advisory names as fixed) in both `authentication-service/pom.xml` and `discovery-service/pom.xml` (same servlet stack, proactively). Confirmed via `mvn dependency:tree` that `tomcat-embed-core`/`tomcat-embed-websocket`/`tomcat-embed-el` all now resolve to `10.1.35`. Full test suites re-run and pass on both services after the bump (authentication-service 44/44, discovery-service all green). `api-gateway` is reactive/WebFlux (Netty, not Tomcat) and was never affected by this one.

**Other notable Critical findings — documented, NOT yet fixed (flagged for deliberate follow-up, not silently patched):**

| Finding | Severity | Affected | Why not auto-fixed here |
|---|---|---|---|
| `libcrypto3`/`libssl3`/`openssl` CVE-2026-63073, CVE-2026-75803 | Critical | All 3 (Alpine base image) | Requires bumping the base image tag. The Dockerfiles **deliberately pin** `eclipse-temurin:21.0.11_10-jre-alpine` with an explicit comment that a floating/different patch previously caused a JIT segfault — re-pinning needs the same deliberate stability verification the original pin did, not a reflexive bump. |
| `spring-security-core`/`spring-security-web` GHSA-9pp5-9c7g-4r83, GHSA-mf92-479x-3373 | Critical | All 3 | Managed by the Spring Boot 3.4.2 BOM; overriding independently of a Spring Boot version bump risks internal version-compatibility issues within Spring Security's own modules. Needs its own test cycle. |
| `netty-handler` 4.1.117.Final GHSA-c4c3-7fpv-j4q5 | Critical | api-gateway | Same reasoning — Spring Cloud Gateway's reactive stack has a tested Netty version; an isolated override needs its own verification. |
| `bcprov-jdk18on` 1.78.1 GHSA-9pwp-9qqc-pr26, GHSA-574f-3g2m-x479 | Critical | api-gateway, authentication-service | Transitive (via jjwt/Spring Security); not a direct dependency, needs dependency-tree investigation to confirm which direct dependency to bump. |

Per the NVD/CVE review process below, these require investigation before a decision to upgrade, suppress, or accept — this register documents them as detected and triaged-for-priority, not yet resolved. Recommended next action: a dedicated, bounded dependency-upgrade pass (separate from this Phase 0 foundation-alignment pass) covering the base image and the Spring Security/Netty/BouncyCastle versions, with its own regression cycle.

**Owner:** Implementation agent
**Status:** OPEN — substantially mitigated (linting, Grype, CI, NVD process all established and real baseline data recorded); remaining work is triaging the specific CVEs found and deciding the Checkstyle enforcement timeline, not standing up the tooling itself.

**Handover follow-up (2026-10-06):** `.github/workflows/ci.yml` exists in the uncommitted tree, but both matrices still cover only Discovery, Authentication, and Gateway. Extend coverage to the existing Learner/Curriculum/Library services as Phase 1 matures. Hosted CI remains unobserved. Fresh Gateway/Library verification ran Checkstyle in report-only mode (823/406 warnings after the bounded API increment); a successful Maven exit is not a clean lint claim. No vulnerability rescan ran in the initial handover/API increment; the later CHG-009 scans below establish a fresh baseline without changing dependency or base-image versions.

**Fresh deployed-image scans after CHG-009 (2026-10-06):** Grype was absent on PATH, but the
existing scanner image was available. Executed Grype 0.119.0 using
`docker run --rm -v /var/run/docker.sock:/var/run/docker.sock anchore/grype:latest docker:<image> -o json`
against the four final deployed images. All native commands exited 0; that is successful scanning,
not vulnerability clearance. JSON and stderr are ignored under each service's
`target/database-isolation-grype.json` / `.stderr.log`. No fresh Gateway/Discovery scan is claimed.

| Service | Critical | High | Medium | Low | Unknown | Total |
|---|---|---|---|---|---|---|
| Authentication | 17 | 88 | 97 | 41 | 1 | 244 |
| Learner | 17 | 88 | 97 | 41 | 1 | 244 |
| Curriculum | 17 | 88 | 97 | 41 | 1 | 244 |
| Library | 17 | 88 | 97 | 41 | 1 | 244 |

**Initial Critical review, implementation-agent review, not suppression:** The 17 matches per
image represent 13 unique CVE IDs (two OpenSSL CVEs each match three packages). Authentication's
executed `mvn -B -ntp dependency:tree` confirmed Tomcat 10.1.35, Spring MVC 6.2.2, Spring Security
core/web 6.4.2 and BouncyCastle 1.78.1. The ignored tree is
`authentication-service/target/database-isolation-dependency-tree.log`. Reviewed source searches
in all four applications found no XsltView, explicit Digest/FORM container authentication,
HTTP/2 setting, GOST cipher or BC PKIX provider call site. Method security uses the default proxy
mode; no private method-security annotations or spring-security-aspects dependency were found.
These observations narrow review scope; transitive/framework paths and deployed overrides have
not been exhaustively assessed, so absence from that search does not establish unreachability.

| Package / scanner Critical IDs | Advisory review and required follow-up |
|---|---|
| Tomcat: CVE-2026-41293, 43512, 43515, 65905, 65182, 68525 | [Apache advisories](https://tomcat.apache.org/security-10.html) assign Low to HTTP/2 header validation, Digest nonce replay and FORM redirect issues; Moderate to unknown-user Digest authentication and extension-pattern method constraints; Important to path-constraint bypass. Scanner severity differs from vendor severity. Fixes start at 10.1.55/58, but Apache also reports later regressions corrected in 10.1.60. Review current patch compatibility rather than blindly adopting a minimum scanner fix. |
| Spring MVC: CVE-2026-47884 / GHSA-pc63-qcmh-9cmg | [Spring advisory](https://spring.io/security/cve-2026-47884/) requires XsltView, a catch-all mapping and implicit view rendering; those conditions were not found in the reviewed REST services. Vendor severity is Medium. The 6.2.20 fix is enterprise-only; 7.0.9 is OSS. The scanner's not-fixed status on this line does not mean no fix exists. Review a coherent supported-stack update. |
| Spring Security core: CVE-2025-41232 / GHSA-9pp5-9c7g-4r83 | [Spring advisory](https://spring.io/security/cve-2025-41232/) requires AspectJ method security plus private annotated methods. Reviewed configuration does not show these conditions. Vendor fix on the installed minor line is 6.4.6, but response-header findings below require separate consideration. No suppression entered. |
| Spring Security web: CVE-2026-22732 / GHSA-mf92-479x-3373 | [Spring advisory](https://spring.io/security/cve-2026-22732/) concerns missing servlet response headers. Existing security configuration writes headers, so review remains relevant; no exclusion is established. OSS fixes include 6.5.9/7.0.4; 6.4.15 is enterprise-only. The documented eager-header workaround changes behavior and needs header/cache/security regression tests before adoption. |
| BouncyCastle: CVE-2026-8763 / GHSA-9pwp-9qqc-pr26; CVE-2025-14813 / GHSA-574f-3g2m-x479 | Vendor [name-constraints advisory](https://github.com/bcgit/bc-java/wiki/CVE%E2%80%902026%E2%80%908763) fixes the trailing-dot email/URI certificate-constraint bypass in 1.85. Vendor [GOST advisory](https://github.com/bcgit/bc-java/wiki/CVE%E2%80%902025%E2%80%9014813) describes counter wrap/keystream reuse, with fixes 1.80.2/1.81.1/1.84. No corresponding explicit application call site was found; framework reachability and upgrade compatibility remain to assess. |
| Alpine libcrypto3/libssl3/openssl 3.5.7-r0: CVE-2026-63073, CVE-2026-75803 | Scanner reports 3.5.8-r0 as fixed. Attempts to retrieve the OpenSSL and Alpine advisory pages failed, and the attempted NVD page returned no usable content; no independent verification of conditions/fix is claimed. Continue trusted-advisory review and deliberate pinned-JRE base-image stability testing. |

**Disposition:** RISK-012 remains OPEN; no dependency upgrade or finding suppression was applied
in CHG-009. The next bounded follow-up is the already-documented dependency/base-image review and
remediation with regression tests, followed by remaining Phase 1 content/UI verification. No
production/release readiness or clean scan claim. Final report-only Checkstyle totals are
Authentication 3,067 / Learner 202 / Curriculum 206 / Library 376; the changed Authentication
handler and migration entrypoint have zero warnings.

---

### RISK-012 remediation increment — 2026-10-07 (CHG-010)

The six existing Java services now use Boot 3.5.16 / Cloud 2025.0.3, Security 6.5.11,
Tomcat 10.1.60 where present, Gateway Netty 4.1.137.Final, BouncyCastle 1.85 and springdoc
2.8.17 where present. Runtime Java remains the verified Temurin 21.0.11_10 manifest pin;
libcrypto3/libssl3/openssl are explicitly pinned at 3.5.9-r0. Alpine's
[v3.23 security database](https://secdb.alpinelinux.org/v3.23/main.json) independently lists
3.5.8-r0 fixes for CVE-2026-63073/75803, resolving the earlier unavailable-advisory limitation.
Versions are confirmed through executed dependency trees and the final packaged JARs, not just
POM declarations. Full verification passes 152 tests across all six services; inherited
Checkstyle warnings and unobserved hosted CI remain open. Local artifact failures/mitigation
are separately recorded as RISK-018. Final Grype 0.119.0 scans validate the expected image tags,
database validity and Java findings. Database build: 2026-10-06T06:32:14Z. No project suppression.

| Final image | Critical | High | Medium | Low | Unknown | Total |
|---|---:|---:|---:|---:|---:|---:|
| Authentication | 1 | 20 | 43 | 14 | 1 | 79 |
| Learner | 1 | 20 | 43 | 14 | 1 | 79 |
| Curriculum | 1 | 20 | 43 | 14 | 1 | 79 |
| Library | 1 | 20 | 43 | 14 | 1 | 79 |
| Discovery | 1 | 19 | 41 | 14 | 1 | 76 |
| Gateway | 0 | 19 | 42 | 14 | 1 | 76 |

The four CHG-009 baselines each had 244 matches/17 Critical; now each has 79/1. A direct
Authentication identifier comparison finds only the MVC advisory among original Critical IDs
still present at any severity. No fresh pre-upgrade count comparison is claimed for Discovery
or Gateway. Library's first 59-match/zero-Critical report omitted Java findings and was rejected
as incomplete; its same-image diagnostic repeat reports the expected Java/MVC findings. The
temporary empty Gateway result was also rejected. See RISK-018 and the phase note.

**Remaining findings and review:** No suppression or exploitability certification is entered.

| Component | Evidence and bounded follow-up |
|---|---|
| MVC 6.2.19, CVE-2026-47884 / GHSA-pc63-qcmh-9cmg | Still scanner Critical in the completed scans. The [vendor advisory](https://spring.io/security/cve-2026-47884/) rates it Medium and requires XsltView with catch-all implicit view rendering. New source search found no application XsltView/ViewResolver usage; framework/deployment paths are not exhaustively assessed, particularly Discovery's supplied dashboard. 6.2.20 is enterprise-only and 7.0.9 is OSS. Keep OPEN; a coherent major-stack update or enterprise-support choice needs its own compatibility/scope assessment. |
| Jackson core/databind 2.21.4 | Completed scans retain five High matches: GHSA-q4xh-88c3-wmh7, p6pp-m3f8-5c89, 7hhh-6rmp-j9qf, cxp5-3px4-pw24 and wv8q-qhhj-9h54. Vendor [core advisory](https://github.com/FasterXML/jackson-core/security/advisories/GHSA-p6pp-m3f8-5c89) identifies string-to-number coercion as a ReDoS path and fixes 2.21.7. Vendor [XML datatype advisory](https://github.com/FasterXML/jackson-databind/security/advisories/GHSA-q4xh-88c3-wmh7) fixes that path at 2.21.6. No XML datatype request field was found, but Library accepts BigDecimal reader progress, so absence of explicit parser calls is not a reachability exclusion. Assess a coherent Jackson BOM patch with request/event/reader regressions; do not suppress. |
| PostgreSQL JDBC 42.7.11, GHSA-j92g-9f8w-j867 | High in completed database-service scans. The [vendor advisory](https://github.com/pgjdbc/pgjdbc/security/advisories/GHSA-j92g-9f8w-j867) fixes 42.7.12 and concerns TLS connections with channelBinding=require and unsupported certificate algorithms. Current Compose datasource settings do not establish those conditions; production TLS/channel-binding remains outside local evidence. Keep upgrade/review open. |
| HttpComponents Core 5.3.6 | Scanner retains High GHSA-hf6x-8p5f-cgmf and GHSA-v3jc-474w-2wm6, reporting 5.4.3 fixes. These are Cloud/foundation transitives; absence of direct application builder calls does not exclude framework use. The attempted Apache mailing-list advisory fetch returned no readable content, so independent vendor-condition verification is not claimed. Assess the client/core stack together before overriding individual transitives. |
| Gateway Netty 4.1.135.Final (initial scan) | Scanner Critical GHSA-c4c3-7fpv-j4q5 / CVE-2026-75595 is rated High by the [vendor](https://github.com/netty/netty/security/advisories/GHSA-c4c3-7fpv-j4q5). Fragmented TLS ClientHello can bypass per-SNI mTLS selection when the fallback SSL context is permissive and no second certificate check exists. No explicit SNI/SPDY/server-SSL configuration was found in application source; deployment/framework paths are not an exhaustive exclusion. Fresh scan also retains five High Netty IDs: GHSA-jppx-w49h-x2qq, mvh2-crg5-v77c, 93wv-jw9v-4972, 6jqx-86gh-f27w and 558v-64gr-wgg4. Patch availability was independently checked; Gateway now aligns all 17 packaged Netty 4.1 modules at 4.1.137.Final. Clean verification passed 39 tests after a generated-class read failure; CRC validation passed 46,955 entries/178 nested archives. Final image/deployed checksums and full live outage/Auth/reader regressions passed; the final Gateway scan reports zero Critical and no Netty matches. This initial Netty finding is remediated within CHG-010; other RISK-012 findings remain open. |
| Java 21.0.11+10 | Scanner retains High CVE-2026-41254 and CVE-2026-47063, reporting 21.0.12 fixes. This increment intentionally retains the runtime patch after the recorded local JVM failure; further JDK patch verification is a separate follow-up. No vendor-condition or unreachability claim yet. |
| Alpine p11-kit, expat, sqlite and zlib | Remaining High IDs: CVE-2026-2100; 66046/93990/76641/76956/76957; 11822/11824; 85091. Actual Alpine v3.23 SecDB lists fixes p11-kit 0.26.2-r0, expat 2.8.5-r0 (covering earlier 2.8.4-r0 fixes), sqlite 3.53.4-r0 and zlib 1.3.2-r1. The zlib scanner has no fix version although vendor data does; that discrepancy must not be described as unfixable. Availability, runtime compatibility and remaining advisories require the next bounded base-package regression cycle. |

**Disposition:** RISK-012 remains OPEN. This increment reduces the reviewed baseline findings;
it does not make images clean, enforce lint/scanner gates, demonstrate hosted CI or establish
release readiness. Routine remaining patch reviews require no owner input; no major-stack or
commercial support decision has been made. Phase 1 content/UI work remains required.

### NVD/CVE Review Process (AGENTS.md §51)

When Grype (or any scanner) reports a finding:

1. **Look up the identifier** (CVE-YYYY-NNNNN or GHSA-xxxx) on [nvd.nist.gov](https://nvd.nist.gov/) or the GitHub Advisory Database to read the actual vulnerability description, not just the scanner's one-line summary.
2. **Check reachability**: is the vulnerable code path actually exercised by this service, or is it a transitive dependency of a dependency that's never invoked here? Grype's EPSS percentile column (shown above) is a starting signal, not a verdict.
3. **Check for a fix version**: if a newer patch version resolves it with no breaking change, prefer upgrading over suppressing.
4. **If unfixable now or a false positive**: record the specific CVE/GHSA ID, the reasoning, and who reviewed it in this Risk Register (as its own `RISK-0xx` entry if material) rather than silently ignoring the scanner output.
5. **Never treat "Critical" severity alone as the deciding factor** — a Critical finding in an unreachable code path matters less than a Medium finding on an internet-facing input path. Severity is scanner-assigned; exploitability in *this* system is a human judgment call.

---

### RISK-013 — Authentication Service Role Model Is Domain-Specific, Not Education-Specific

**Date Identified:** 2026-10-02
**Category:** ARCHITECTURE
**Affected Components:** `authentication-service` (`DemoDataInitializer`, `roles`/`permissions` tables)

**Description:**
Current demo roles are `CELL_LEADER` and `MEMBER` (church cell-group domain). AGENTS.md §7/§12 defines Authentication Service as owning `User`/`Credentials`/`Roles`/`Permissions`, with education-specific roles (e.g. `LEARNER`, `TEACHER`, `TUTOR`, `ADMIN`) expected to be layered in during Phase 0/Phase 1, not invented ad hoc per service.

**Probability:** Certain
**Impact:** Low–Medium — the role/permission *mechanism* (roles, permissions, role_permissions, user_roles tables) is reusable and schema-correct; only the seed data and demo roles are domain-specific.
**Severity:** Low

**Mitigation:** Replaced demo roles/demo data with generic platform roles as part of CHG-001 (SUPER_ADMIN/ADMIN/USER — see Change Register for why `USER` rather than a named education role like `LEARNER` was chosen).

**Owner:** Implementation agent
**Status:** RESOLVED (CHG-001 implemented)

---

### RISK-014 — Kafka Consumer-Group Coordination Is Broken Platform-Wide (pre-existing, newly discovered)

**Date Identified:** 2026-10-02
**Category:** INFRASTRUCTURE
**Affected Phase:** Phase 1 (discovered while building library-service's `LearnerProjectionConsumer`)
**Affected Components:** The `kafka` service in `docker-compose.yml` (single-broker KRaft mode, `apache/kafka:3.8.0`) — affects **every** Kafka consumer in the platform, not just the one that surfaced it.

**Description:**
No Kafka consumer in this platform has ever successfully joined a consumer group. `@KafkaListener` beans subscribe and fetch cluster metadata successfully, but the join-group handshake (`FindCoordinator` → `JoinGroup` → `SyncGroup`) never completes — no partition is ever assigned, no message is ever delivered, and critically, **no exception is thrown anywhere** (client or application code), so the failure is completely silent.

Root cause chain, each step confirmed by hand, not assumed:
1. `KAFKA_AUTO_CREATE_TOPICS_ENABLE: "false"` (set to force explicit topic provisioning via `infra/kafka/topics.conf`) **also blocks the broker's own internal `__consumer_offsets` topic from being created.** Broker logs showed an endless loop: `Sent auto-creation request for Set(__consumer_offsets) to the active controller` — repeating indefinitely, never succeeding. **Fixed**: added `__consumer_offsets:3:1` to `infra/kafka/topics.conf` as an explicitly provisioned topic (CHG-004). Confirmed via broker logs that `GroupCoordinator` successfully elected itself for all 3 partitions immediately after.
2. **Even with `__consumer_offsets` present, consumer-group coordination still does not work.** `kafka-consumer-groups.sh --describe` (the Kafka CLI's own admin tool, not application code) fails with:
   ```text
   TimeoutException: Call(callName=describeConsumerGroups(api=FIND_COORDINATOR)...) timed out
   Caused by: DisconnectException: Cancelled describeConsumerGroups(api=FIND_COORDINATOR) request
   ... due to node 1 being disconnected
   ```
   This is the **same broker** that successfully serves every other request type (metadata, produce, topic admin) — only `FIND_COORDINATOR` fails, and it fails for the CLI admin client exactly as it does for application `@KafkaListener` consumers. This independently confirms the bug is broker-side, not specific to Spring Kafka or any one service's code.
3. **Attempted fix: bump `apache/kafka:3.8.0` → `3.9.0`.** Tested in isolation (not against the full stack) with a clean `kafka-data` volume (KRaft metadata can differ between versions). Result: a *different* failure — `3.9.0` added a stricter startup-time validation that rejects the current `KAFKA_LISTENERS`/`KAFKA_ADVERTISED_LISTENERS` combination outright (`advertised.listeners cannot use the nonroutable meta-address 0.0.0.0` — from `KafkaConfig.validateValues`). This is not a drop-in fix; it requires adapting the KRaft listener configuration for the newer broker's stricter rules, which is a separate, bounded piece of work, not attempted in this pass. **Reverted to `3.8.0`** (confirmed working for everything except consumer groups) rather than leave the stack in a newly-broken state.

**Probability:** Certain (already present, confirmed reproducible)
**Impact:** High for any feature that depends on Kafka *consumption* (the `education.learner.events` → `library_schema.learner_projections` flow this was discovered through; the pre-existing `authentication-service` `ServiceQueryConsumer`, which was built but — per this finding — has apparently never actually received a message in any environment using this compose file). **No impact on Kafka *production*** — every event-publishing path verified so far (`UserCreatedEvent`, `LearnerCreated`, etc., confirmed via real partition-offset counts in earlier verification passes) works correctly; only the consuming side is affected.
**Severity:** High — this blocks the documented "interested consumers create local projections" pattern (docs/platform/05-system-architecture.md) that AGENTS.md §28 establishes as the platform's *normal* mechanism for cross-service data needs. Every future phase that relies on this pattern (Learning, Assessment, Learner Progress all need equivalent local projections) is blocked until this is fixed.

**Mitigation:** Not yet resolved. Recommended next steps for whoever picks this up:
- Investigate whether a corrected `3.9.x`+ listener configuration (`controller.listener.names` / advertised-listener adjustments) resolves both the original bug and the new validation error together.
- Alternatively, try a different Kafka distribution image (e.g. `confluentinc/cp-kafka` or `bitnami/kafka`) known to have more mature single-node KRaft defaults, as a faster unblock than hand-tuning `apache/kafka`'s listener config.
- Whatever the fix, re-verify with the exact same method used to find this bug: `kafka-consumer-groups.sh --describe --group <any-group>` succeeding is the authoritative signal — client-side `Subscribed to topic` log lines are not, since they appear even when coordination silently never completes.

**Contingency:** `library-service`'s `ReaderService` fails safe in the meantime — a caller whose learner profile was never projected gets a clear `409 LEARNER_NOT_PROJECTED`, not a hang or a 500. The REST APIs for reader-state/bookmarks are fully built and unit-tested; only the Kafka-fed projection step cannot be verified end-to-end until this is fixed.

**Owner:** Implementation agent (revalidation); maintainer if a future infrastructure decision is needed
**Status:** RESOLVED for the tested local stack on 2026-10-06; earlier root-cause attribution not independently established

**Handover evidence:** The existing Kafka 3.8.0 stack successfully coordinated both a fresh CLI group and the library-service group after Docker Desktop was restored and Compose started on retained volumes. Two new real profile-creation events produced usable library projections, verified through the reader/bookmark API; the library consumer committed both records with zero lag. No Kafka config/image change or data reset was necessary. The recorded mismatch between manually provisioned offsets-topic partitions and Kafka defaults exists, but current successful consumption does not justify treating it as a proven cause or changing configuration blindly. See BLOCK-003 and the Phase 1 note. Event durability and failed-record loss remain open as RISK-015.

**Subsequent increment:** CHG-007 and the evidence below resolve RISK-015 for the tested flow.
The historical coordination diagnosis remains unconfirmed; the new DLT supports recovery rather
than changing broker coordination configuration.

### RISK-015 — Learner Integration Events Lack Documented Delivery Guarantees

**Date Identified:** 2026-10-06
**Category:** DATA / ARCHITECTURE
**Affected Components:** `learner-service` EventPublisher/LearnerService; `library-service` LearnerProjectionConsumer/KafkaConfig
**Evidence:** LearnerService sends asynchronously within its profile transaction; no outbox migration exists. EventPublisher uses Java class name `LearnerCreatedEvent`, string version `"1.0"`, and omits `aggregateType`. LearnerProjectionConsumer catches processing errors and acknowledges unconditionally in `finally`; no explicit retry/DLT recovery is configured.
**Conflict:** AGENTS.md §§32–37 and Kafka architecture §§16–17, 37–48 require stable business facts, the standard envelope, reliable publication, and controlled consumer failure handling. The phase note's previous "no deviations" statement was incorrect.
**Impact:** A committed learner profile can lack a usable projection; failed projection processing can permanently advance the consumer offset. The current successful-path unit tests do not establish durability.
**Mitigation:** Implement the documented transactional outbox in the learner-owned schema; align versioned event contracts with compatibility for existing records; verify rollback/publication retry and consumer failure recovery before declaring end-to-end durability.
**Owner:** Implementation agent
**Status:** RESOLVED for the tested LearnerCreated-to-Library integration (2026-10-06)

**Implementation update (2026-10-06):** The documented outbox, standard version-1 envelope,
legacy compatibility, atomic projection, post-commit acknowledgement and confirmed retry/DLT
recovery are implemented. Full verification passes 16 Learner / 28 Library tests with zero
failures/errors/skips, including actual PostgreSQL and embedded Kafka failure scenarios.
Infrastructure provisioned the matching DLT. Live verification passed broker-outage profile
creation, retained intent/retry and subsequent publication, duplicate-safe projection, rejected
version isolation on the DLT, three-service Jaeger propagation and the reader API regression.
Cleanup restored normal authentication configuration and a healthy stack. Image/YAML/script
failures and fixes are recorded in the phase note. See CHG-007 and the recovery runbook; this
does not verify all platform publishers or production operational maturity/phase exit criteria.

### RISK-016 — Schema Selection Is Not Database Permission Isolation

**Date Identified:** 2026-10-06
**Category:** SECURITY / DATA
**Affected Components:** Compose database credentials; foundation and Phase 1 service datasource settings
**Evidence:** Each service sets its own schema, but Compose supplies the PostgreSQL `postgres` account to each database-owning service. No per-service role/grant provisioning was found under `infra/`.
**Runtime evidence:** Read-only inspection in the retained PostgreSQL container returned `current_user=postgres`, `rolsuper=true`; the shared credentials are a superuser, not a role restricted to one service's schema.
**Conflict:** Roadmap §§17/22 and AGENTS.md §§25–27 require service schema ownership and cross-schema isolation; the current configuration proves separation of tables, not denial of access.
**Impact:** Database credentials do not enforce the documented service boundaries. Phase 0's broad VERIFIED label must not be read as verification of permission isolation.
**Mitigation:** Configure per-service database roles within the existing PostgreSQL architecture, review ownership of already-created schemas non-destructively, and test allowed own-schema operations plus denied cross-schema access. Keep the historical verification record and this gap both visible.
**Owner:** Implementation agent
**Status:** RESOLVED for the four tested active service principals (2026-10-06).

**Resolution evidence:** CHG-009 provisions distinct restricted Authentication/Learner/Curriculum/
Library login and schema-owner roles, required password injection and revoked PUBLIC/cross-service
grants. One guarded transaction adopts retained schema/table/sequence ownership; all 21 table row
counts match before and after adoption. No data reset, administrator password rotation, applied
migration edit, new domain schema or cross-service database reference. Authentication's unchanged
legacy schema-creation migration runs through a one-shot entrypoint in its existing artifact;
runtime roles never receive database CREATE or administrator credentials. Six real PostgreSQL
tests cover fresh/retained migrations, role denial, repeatability and guarded failures. Full
verification passes 107 tests across the four services. Live password-authenticated own-schema
CRUD and denied cross-schema read/write/DDL/role switching checks passed; all four application
containers are healthy on their restricted credentials. Cross-schema FK count is zero. API,
Kafka/DLT/duplicate, Jaeger and reader regressions also passed, with normal 2FA restored. Scope
excludes future services, production secret management/rotation and deployment network exposure;
RISK-012 and the broader future architecture risks remain open. See the Phase 1 note and database
provisioning runbook for exact files, commands and evidence limits.

### RISK-017 — Authentication Validation Errors Use the Generic Logging Handler

**Date Identified:** 2026-10-06
**Category:** SECURITY / PRIVACY / API
**Affected Component:** Authentication GlobalExceptionHandler and public signup validation.
**Evidence:** A local `POST /api/v1/auth/public/signup` with `{}` returned HTTP 500 rather than
400. The inherited generic handler catches MethodArgumentNotValidException and logs its full
stack/message, including field rejection details. Source permits password/confirmPassword
validation; invalid non-null submitted values may therefore appear in logs. The executed empty
fixture contained no password or token, so actual credential disclosure was not tested or inferred.
**Impact:** Invalid client input is misclassified as a server failure; rejected secret values
could be unnecessarily exposed through operational logs. Authentication's docs endpoint remains
protected (401), which is expected behavior rather than a routing failure.
**Mitigation:** Add explicit validation handling with safe field/error codes and HTTP 400,
avoiding logging or returning rejected values. Verify secret redaction and signup regression
before closing this risk. Do not weaken documentation/authentication access for test readiness.
**Owner:** Foundation maintenance / implementation agent
**Status:** RESOLVED for the tested Authentication validation/malformed-body paths (2026-10-06).

**Resolution evidence:** Explicit handlers return 400 `VALIDATION_FAILED` with field names and
constraint codes, or 400 `INVALID_REQUEST_BODY`, without rejected values or exception messages.
Before the fix, regression fixtures confirmed that synthetic rejected passwords and malformed
input appeared in logs; this establishes the failure with test data, not real-user disclosure.
The initial handler-only rerun corrected statuses but still exposed values through Spring MVC
DEBUG diagnostics. An explicit `logging.level.org.springframework.web: INFO` guard now protects
deployment and test configuration, including Boot debug mode. Full Authentication verify passed
51 tests, zero failures/errors/skips; the seven new checks were rerun with debug explicitly enabled.
Live rebuilt-container checks passed all error/status, normal signup/OTP, Gateway/backend denial,
log privacy and Jaeger validation-trace assertions. No 2FA setting was changed. See CHG-008 and the
active phase note. This does not claim all Authentication logging paths are privacy-audited;
RISK-012 vulnerabilities/lint remain open; subsequent CHG-009 resolves RISK-016 for four principals.

### RISK-018 — Local Build and Image Artifact Integrity Is Intermittent

**Date Identified:** 2026-10-07
**Category:** BUILD / INFRASTRUCTURE / VERIFICATION
**Evidence:** During CHG-010, Authentication and Gateway verification encountered missing or
unreadable generated classes; Library tests passed but JAR assembly could not read a generated
model directory. Clean per-service reruns subsequently passed. A packaged Learner container then
failed with a Spring Security ClassFormatError. Its copied runtime JAR had the same length but a
different SHA-256 from the verified local JAR; its embedded Security library also differed.
The local library hashes matched across four services and the Maven cache. The Netty patch rerun
again failed to read two generated Gateway classes before tests could run. Library's first image
scan reported only OS/JVM matches (59 total, no Java archives); verbose repeat scanning of the
same image produced 79 matches including 20 Java matches and the known MVC Critical. Local
Library CRC verification passed 68,510 entries/167 nested archives. Treat the first scan as
incomplete, not a clean image. These observations accompany the earlier cached Docker CRC
failure; a common root cause is not established.
**Impact:** A passing source test run does not by itself establish integrity of a local image or
deployed artifact. An altered runtime artifact can prevent startup or undermine verification.
**Mitigation:** Preserve failed artifacts/logs under ignored target directories, rerun clean
verification where outputs fail, use an uncached uncompressed image export when required, and
compare final image/container JAR checksums with the exact verified artifact before accepting
runtime evidence. Do not delete retained database/Kafka volumes or weaken security to recover.
**Owner:** Local build/environment maintenance
**Status:** OPEN — root cause remains unknown; successful recovery is scoped mitigation.
**Evidence paths:** `learner-service/target/security-upgrade-failed-runtime.jar`,
`learner-service/target/security-upgrade-image-rebuild.log`, and
`scripts/verification/target/security-upgrade-evidence/`. A checksum-verified copy of the failed
JAR is also at `scripts/verification/target/artifact-integrity-evidence/learner-failed-runtime.jar`
so a future Learner Maven clean does not erase the only preserved bytes.
**Recorded SHA-256:** verified Learner JAR
`de611518bd74379b9ff788e4a91367091900c9384f44201e9eb2c1194c62ffe2`;
failed runtime/archive
`5358eb6e1827dde7b8ca876b6e6cb7fea3cdb57951d370f4aaec0acf20152a1b`.

**2026-10-08 CHG-012 recurrence:** Library incremental test compilation reported missing
generated class files. Clean regeneration and all 38 Library tests passed; final packaging CRC,
image/deployed JAR checksums and complete Grype Java coverage passed. The initial failure log
is retained under `scripts/verification/target/library-privacy-evidence/`. Root cause remains
unknown; the existing RISK-018 status is unchanged.

### RISK-019 — Library Malformed-Body Error and Privacy Handling

**Date Identified:** 2026-10-07
**Category:** API / PRIVACY / VERIFICATION
**Source evidence:** While reviewing CHG-011 reader binding, Library's
`exception/GlobalExceptionHandler.java` has an Exception fallback that logs the full exception
and returns HTTP 500, and no explicit HttpMessageNotReadableException handler. Its reader
controller accepts a JSON ReaderStateRequest containing a private position and BigDecimal
percentage. The new binding tests exercise valid requests, not malformed-body handling.
**Risk:** Jackson binding failures can reach that fallback, misclassifying client input and
potentially placing submitted values in exception logs. This is source evidence; no live leak
or negative-request result is claimed in CHG-011.
**Mitigation / next verification:** Exercise malformed and invalid-number reader requests with
private-value canaries through MVC and the authenticated API; confirm safe HTTP 400 and absence
from logs/traces, including debug logging. Correct the existing handler/logging guard where
required, preserving backend identity enforcement and normal Authentication defaults.
**Owner:** Phase 1 Library implementation
**Status:** RESOLVED for tested unreadable-body and MVC request/response privacy paths (CHG-012,
2026-10-08); not an exhaustive Library exception/privacy audit.

**2026-10-08 CHG-012 update:** Seven actual MVC/security-filter tests reproduced the issue:
six failed before the correction, including HTTP 500 and synthetic private input in debug
logs; anonymous denial passed. A fixed 400 unreadable-body handler and the existing platform's
MVC INFO logging guard are implemented. Full Library verification passed 38 tests and final
focused packaging passed seven; Checkstyle remains at the inherited 376 report-only warnings.
Live Gateway/backend safe 400, anonymous 401, unchanged reader data, valid private state
round-trip and two-learner isolation passed with Library Boot debug enabled. Private canaries
were absent from logs and the Gateway/Library trace aa356308a00f4f0bbf66870ad5919908.
Normal Library/Authentication configuration and OTP/privacy were restored and verified.
Updated image CRC/identity and Grype coverage passed (67 findings remain under RISK-012).
This is a corrected local test defect; no production-data exposure or full exception audit is claimed.

### RISK-012 follow-up review — 2026-10-07 (CHG-011)

Jackson BOM 2.21.7 and PostgreSQL JDBC 42.7.12 passed six-service Maven/dependency-tree,
CRC/version/identity, retained-data and live regression checks. All six final image scans now
passed after the cache recovery recorded below. The attempted scanner-cache transfer
coincided with local tool/API stalls that cleared after cancelling only that transfer. Strict HTTP and
Compose health passed without service restarts; incomplete temporary tool storage was removed,
and the original Grype cache and platform volumes remain. See the phase note for rejected
probe output and cancellation details. Subsequent shared-cache checksum failures were preserved;
a single explicit refresh and sequential remaining scans succeeded. Per-scan auto-update was
disabled after refresh; checksum validation and the normal 120-hour age limit remained enabled.

Final Grype 0.119.0 / DB built 2026-10-07T06:31:48Z: Authentication/Learner/Curriculum/Library
each 67 matches (1 Critical/14 High/37 Medium/14 Low/1 Unknown), Discovery 65
(1/14/35/14/1), Gateway 65 (0/14/36/14/1). Previous totals were 79/76/76 respectively.
No Jackson/JDBC findings remain in these six reports. All expected image repository digests and
rootfs layers, DB validity/hash/age, and Java coverage passed. Known MVC and other findings
remain; this verifies CHG-011 remediation scope, not a clean scan or release readiness.
RISK-018 remains open for the unproven local integrity cause; RISK-019 remains a separate
Library malformed-body/privacy follow-up. No suppression was added.

Remaining base-runtime review found a source disagreement for CVE-2026-41254. Grype's
OpenJDK 21.0.11+10-LTS CPE match rates it High and lists a 21.0.12 fix; the
[published CVE record](https://cveawg.mitre.org/api/cve/CVE-2026-41254) describes LittleCMS
through 2.18 with a local CVSS v3.1 score 4.0 (Medium) integer overflow. These differ in product mapping
and severity. Review the JRE's bundled native component and upstream patch mapping before
calling it a false positive, unreachable or independently fixed. No suppression is entered.

The [CVE-2026-47063 record](https://cveawg.mitre.org/api/cve/CVE-2026-47063) confirms a
Java Libraries issue, CVSS 7.5/High, affecting Java 21.0.11; attacker input reaching library
APIs is material. Local library/API reachability has not been exhaustively established.
NVD pages returned no readable content and OpenJDK's July advisory fetch returned 403;
the Oracle July advisory was readable, without a usable matched table row in this retrieval.

The [vendor Alpine 3.23 Dockerfile](https://github.com/adoptium/containers/blob/main/21/jre/alpine/3.23/Dockerfile)
currently specifies jdk-21.0.12.1+1, supported by its
[official release](https://github.com/adoptium/temurin21-binaries/releases/tag/jdk-21.0.12.1%2B1).
A guessed 21.0.12+7 release URL returned 404; it is not candidate evidence. Future runtime
pinning still requires exact image/digest availability and stability/regression verification;
the current runtime was not changed. Alpine SecDB independently reconfirms the recorded
p11-kit/expat/sqlite/zlib fix versions. This review alone does not verify package availability.
RISK-012 and RISK-018 remain OPEN; no owner decision is required for routine patch investigation.

HttpCore vendor-condition review is now supported by the Apache-assigned published records:
[CVE-2026-54399](https://cveawg.mitre.org/api/cve/CVE-2026-54399) (GHSA-hf6x-8p5f-cgmf)
concerns memory exhaustion from excessive HTTP/1.1 headers/length;
[CVE-2026-54428](https://cveawg.mitre.org/api/cve/CVE-2026-54428) (GHSA-v3jc-474w-2wm6)
concerns oversized HTTP/2 HPACK blocks before SETTINGS acknowledgement applies the header limit.
Both records affect 5.4.2 and earlier. The records were retrieved directly after the web reader
could not open them; Apache's mailing-list page still returned no readable body. The executed
dependency tree shows client5 5.5.2 and core5/core5-h2 5.3.6, plus legacy client 4.5.3.
[Apache's Client 5.6.4 dependency page](https://hc.apache.org/httpcomponents-client-5.6.x/5.6.4/httpclient5/dependencies.html)
lists core5/core5-h2 5.4.3, providing a coherent candidate pair for a later compatibility and
runtime regression cycle. No HttpComponents declarations changed in CHG-011, no framework
reachability exclusion is claimed, and legacy/current client Medium findings also remain open.

## RISK-020 — Phase 1 frontend and object-store dependency baseline

**Date:** 2026-10-08. **Status:** OPEN; reviewed local-development limitation, not a clean
production security sign-off. Owner: dependency/runtime maintenance.

New pinned frontend image scan (Grype 0.119.0, valid database built 2026-10-07) reports 51 matches:
0 Critical, 17 High, 25 Medium, 9 Low. Every reported npm artifact is in the base image's global
`/usr/local/lib/node_modules/npm/node_modules/` tree (brace-expansion, http-cache-semantics,
ip-address, postcss-selector-parser, tar, undici). The runtime starts `node server.js`, not npm;
the application production dependency audit reports zero vulnerabilities. This is a deployment
reachability assessment, not removal or suppression of those packages. Base-image OS findings
remain, including OpenSSL, zlib and BusyBox. Update the pinned base in a bounded maintenance task.

The pinned private SeaweedFS image reports 31 matches: 0 Critical, 9 High, 14 Medium, 8 Low.
These are installed Alpine OpenSSL/zlib/nghttp2/BusyBox packages. Its S3 endpoint has no host
port and is reached only by Library with server-held credentials. Phase 1 uploads only curated
starter bytes, not arbitrary user files. These constraints reduce exposure but do not establish
complete non-exploitability; retain the findings for deployment and upload-scope expansion.
[Alpine's nghttp2 advisory](https://security.alpinelinux.org/vuln/CVE-2026-58055) concerns nghttpx
Upgrade/Content-Length proxy behavior; the local configuration does not deploy that proxy.
The scanner identifies available zlib/nghttp2 fixes; no package finding has been suppressed.

Development-only npm audit reports five High findings along one braces dependency chain used
by the Next.js lint configuration. The [reviewed advisory](https://github.com/advisories/GHSA-vfj7-8cjw-p6xm)
identifies stack exhaustion for deeply nested patterns and lists no patched version. It is absent
from the application production dependency audit. Do not accept npm's suggested breaking Next.js
lint-major downgrade as an automatic repair. Restrict lint input to the repository and monitor
upstream releases. No browser-controlled pattern reaches this development tool in the app.

Evidence: ignored `scripts/verification/target/phase-01-completion/*grype.json` and
`frontend-audit-initial.json`. RISK-012 covers the existing reviewed Java/image/lint baseline;
RISK-018 still requires CRC/image identity checks. Final Library checksum-fix image scan passed
coverage/identity checks: 67 findings, including eight Java matches and one Critical. The initial
59-match OS-only result was rejected; the exact deployed-image retry is recorded in
`library-final-retry-grype.json`. No clean-security claim is made.

### RISK-012 extension - Learning backend artifact (2026-10-09, CHG-014)

The new Learning executable JAR was scanned with Grype 0.119.0 and the valid database built
2026-10-07T06:31:48Z. Normal hash and 120-hour age validation stayed enabled. Complete JSON reports
seven Java matches: one Critical (spring-webmvc 6.2.19), two High (httpcore5/httpcore5-h2 5.3.6),
four Medium (httpclient 4.5.3, log4j-api 2.24.3, lz4-java 1.10.1, httpclient5 5.5.2). Every
package/version/advisory tuple also occurs in the reviewed final Library baseline; no suppression.

The [Spring advisory](https://spring.io/security/cve-2026-47884/) was checked again: its conditions
involve XSLT rendering with implicit view names and a catch-all mapping. Learning's source has
only explicit JSON goal routes, with no XsltView/view resolver configuration. This is a scoped
source assessment, not a general framework exclusion or production approval. Other findings
retain the existing review/remediation follow-up. No major Spring-stack upgrade is introduced
incidentally with goals. RISK-012 stays OPEN.

Evidence: `learning-service/target/grype.json` and `grype.stderr.log`; directory scan contains
only the CRC-checked executable JAR, whose SHA-256 is in the Phase 2 note. Runtime image/JRE/OS
security and deployment reachability still require review when Learning is deployed. This artifact
report must not be presented as a container scan or evidence of a running Learning service.

### CHG-015 Learning runtime review (2026-10-09)

RISK-012 remains OPEN. Final Learning image: 66 matches (1 Critical, 14 High, 36 Medium, 14 Low,
1 Unknown), including seven Java findings. All package/version/advisory tuples occur in the reviewed
final Library baseline. Image repo digest and all nine filesystem layers match; Grype DB/hash/age
checks remain enabled and valid. No suppression or clean-security claim. Gateway still reports
825 inherited lint violations. Frontend production audit has zero findings. RISK-018 remains open
despite passing final CRC/hash/coverage checks. Evidence: ignored phase-02-goals/security-review.json
and learning-image-grype-rerun.json. The resolved historical projection gap is in the issue register.
