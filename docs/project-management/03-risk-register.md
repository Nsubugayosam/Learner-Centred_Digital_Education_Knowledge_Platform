# RISK REGISTER

## Learner-Centred Digital Education and Knowledge Platform

**Last Updated:** 2026-11-19
**Updated By:** CHG-079 demo credential log privacy follow-up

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

### CHG-016 activity image review (2026-10-09)

Final rebuilt/deployed Learning image has the same 66 finding tuples as CHG-015, including seven
Java findings and one Critical. Grype DB/hash/age, nine-layer/digest identity and packaged/deployed
JAR CRC/SHA checks passed. RISK-012 and RISK-018 remain OPEN; this adds no clean-security claim.
No dependency or infrastructure technology was introduced. Evidence: ignored
scripts/verification/target/phase-02-activities/security-review.json and complete Grype report.

### CHG-017 refreshed Learning image review (2026-10-16)

RISK-012/018 remain OPEN. Grype 0.119.0 with valid database built 2026-10-15T06:30:36Z reports
72 Learning image matches: 2 Critical, 15 High, 39 Medium, 15 Low, 1 Unknown; 13 Java matches.
The image repository digest and all nine filesystem layers match the deployed/tested image.
The stale October 7 database was refreshed with normal checksum/age validation, not bypassed.
Six additional package/version/advisory tuples are now reported; application dependencies were
not changed by practice/revision. `mvn dependency:tree` confirms spring-webmvc 6.2.19 through
starter-web and at.yawk.lz4:lz4-java 1.10.1 through kafka-clients 3.9.2.

- New scanner Critical GHSA-j9f9-w8pj-32f8 / CVE-2026-47890 is rated Low by the
  [Spring advisory](https://spring.io/security/cve-2026-47890/): it concerns attacker-controlled
  view fragments sent through SSE. Source inspection found no SSE emitter, event-stream response,
  fragment renderer or view resolver in Learning; its explicit controllers return JSON. The earlier
  [XsltView advisory](https://spring.io/security/cve-2026-47884/) was rechecked; no XSLT rendering
  is configured. These are scoped exposure assessments, not removal of the vulnerable dependency
  or a blanket framework exclusion. Preserve both scanner Critical ratings in the evidence.
- New LZ4 advisories concern [frame buffer amplification](https://github.com/yawkat/lz4-java/security/advisories/GHSA-gm45-99xc-r7wv),
  [legacy-block allocation](https://github.com/yawkat/lz4-java/security/advisories/GHSA-4v53-57pg-c464),
  [length-based allocation](https://github.com/yawkat/lz4-java/security/advisories/GHSA-6cx8-rjf8-pr8g),
  [recursive empty blocks](https://github.com/yawkat/lz4-java/security/advisories/GHSA-343h-94h5-c4wr),
  and [native-library extraction](https://github.com/yawkat/lz4-java/security/advisories/GHSA-mcr4-qmvw-px4g).
  The last is scanner High/vendor Low and requires another local user able to race writes in the
  same temporary directory. Learning runs as spring:spring with no shared host/container mounts
  or user-code execution. It exposes no LZ4 request decoder; Kafka remains a transitive compression
  path, so complete unreachability is not claimed. The upstream fixes are in 1.11.2/1.11.4.

Follow-up: assess a coherent LZ4 client update across affected services with Kafka regressions,
and the already recorded Spring-stack/base-image maintenance. Existing local-development scope
and restricted use remain the review context; this is not approval for production/public deployment.
No findings were suppressed or reclassified in the scan. Full evidence and tuple comparison:
scripts/verification/target/phase-02-practice/learning-image-grype.json and learning-security-review.json;
dependency path: learning-service/target-practice-dependencies.log.

CHG-017 frontend refresh (2026-10-16): exact repository digest/seven layers validated with the
same valid October 15 database. All 51 findings match the reviewed RISK-020 baseline: 0 Critical,
17 High, 25 Medium, 9 Low. npm findings remain in the base image's global npm tree; production npm
audit rerun reports zero. RISK-020 remains open. Local phase closure does not imply a clean image.

### CHG-019 consolidation review (2026-10-16)

RISK-002 is being mitigated by the approved Knowledge/Learning deployment consolidation. Data
retention and module-coupling checks are required before verification; see ADR 0002 and the execution
record. Existing RISK-012/018/020 remain open. No new vulnerability or data-loss claim is inferred.

### CHG-019 post-consolidation Grype review (2026-10-20)

RISK-012/018/020 remain OPEN. Grype 0.119.0 scanned both freshly built consolidated images.
Knowledge (first scan of this merged image, Curriculum+Library): 75 matches — 2 Critical, 16 High,
41 Medium, 15 Low, 1 Unknown. Learning (Assessment module added): 74 matches — 2 Critical, 16 High,
40 Medium, 15 Low, 1 Unknown, versus the CHG-017 pre-consolidation baseline of 72/2/15/39/15/1.
The one-High/one-Medium increase matches ordinary database drift between scan dates, not a new
application dependency: `mvn dependency:tree` was rerun for both services and confirms unchanged
versions (`spring-webmvc:6.2.19`, `at.yawk.lz4:lz4-java:1.10.1`, `kafka-clients:3.9.2`), identical
to the already-reviewed Learning baseline.

Both Critical findings in both images are the same previously reviewed pair — GHSA-pc63-qcmh-9cmg
/ CVE-2026-47884 (XsltView path limitation) and GHSA-j9f9-w8pj-32f8 / CVE-2026-47890 (SSE fragment
corruption) — rated Medium/Low by the vendor and requiring XsltView or SSE-fragment rendering that
these REST-only services do not configure. A fresh source search of both consolidated codebases
(`knowledge-service/src`, `learning-service/src`) found no XsltView, SseEmitter, `text/event-stream`,
fragment renderer, view resolver or template engine (Thymeleaf/Freemarker/Velocity) anywhere. This
is the same scoped-exposure assessment already recorded for CHG-017, now confirmed unchanged by the
consolidation; no scanner Critical rating was suppressed or reclassified. Consolidating Curriculum
and Library into one process, and Assessment into Learning, introduced no new Critical/High finding
and no new vulnerable dependency. Evidence: scratchpad `knowledge-grype.json` / `learning-grype.json`
(session-local, not committed). Follow-up remains the same coherent Spring/LZ4 stack update tracked
under RISK-012/018.

## RISK-021 — Next.js CLI Security-Advisory Gate on the Installed Frontend Version (2026-10-23, CHG-030)

**Date:** 2026-10-23. **Status:** CLOSED (2026-11-09, CHG-070: `next` upgraded from `16.4.0` to `16.4.1`, runtime image updated to `node v24.22.2` + `zlib 1.4-r0`, Grype scan confirmed 0 Critical / 0 High, and Playwright verified on desktop and mobile Chromium). Owner: dependency/
runtime maintenance.

While building the frontend for CHG-030 (Progress UI), `next build` (Next.js 16.4.0, installed
per `frontend/package.json`) halted with `SecurityFatalError`: "Your version of Next.js is
affected by a known security vulnerability," recommending `next upgrade --agent=security`. The
build succeeds on an immediate retry (the tool's own documented behaviour — it stops once to
surface the recommendation, then continues), and the production bundle this session built and
deployed is unaffected functionally; `npm run typecheck`/`npm run lint`/`npm run build` are all
clean otherwise. This is a genuine upstream advisory against the installed Next.js version, not
a false positive or a finding about this session's own code.

An upgrade was deliberately not performed as part of CHG-030: Next.js is the platform's one
shared frontend framework (AGENTS.md §39), so a version bump is a wider-blast-radius change that
needs its own regression pass across every existing Playwright journey (currently 12/12 passing
across Phases 1-4), not something to fold silently into an unrelated feature slice
(AGENTS.md §91/92 — keep changes bounded; do not silently change what a slice touches).

**Recommended next action:** a bounded, dedicated maintenance task — read the specific advisory
`next build` references, upgrade Next.js (and React/React DOM if the advisory requires a paired
bump), rerun `npm run typecheck`, `npm run lint`, `npm run build`, and the full Playwright suite
(desktop + mobile Chromium) before treating the upgrade as safe. Do not accept a major-version
bump without checking it against the App Router/Turbopack conventions this frontend already
depends on.

## RISK-022 — AI Model Provider Has Never Been Exercised Against a Real Key (2026-10-23, CHG-034)

**Date:** 2026-10-23. **Status:** OPEN; a known, deliberate boundary, not an oversight. Owner:
whoever provisions a real `OPENAI_API_KEY`.

CHG-034 built the full RAG indexing pipeline, the OpenAI provider adapter, and the Explain
learner capability, and live-verified every graceful-degradation path with no
`OPENAI_API_KEY` configured in this environment (correctly — ADR 0004's instruction was to read
the key from the environment only, never to fabricate or request one out of scope). This means:

- No real embedding has ever been computed or stored — every indexed chunk is `PENDING`, never
  `EMBEDDED`.
- No real grounded explanation has ever been generated — every live `/explain` response so far
  is the honest `INSUFFICIENT_CONTEXT` degraded message.
- The architecture document's Cost Management section (§101-103) and AI Safety Categories
  (§85) have not been exercised against real token usage, real latency, or a real provider
  failure mode (rate limiting, content-policy refusal, timeout).

`OpenAIProvider` itself is unit-tested against a mocked SDK client (`test_providers.py`), and
every consumer (`indexing`/`retrieval`/`explain`) is integration-tested against a real,
deterministic `FakeProvider` exercising the identical code paths a real provider would use — so
the application-side logic is genuinely verified. What remains unverified is specifically the
boundary this ADR drew on purpose: the real network call itself.

**Recommended next action, once a real key is provisioned:** confirm one real embedding
round-trips correctly into `chunks.embedding` (via the admin re-index endpoint against a real
published concept), confirm one real grounded `/explain` response including correct source
citations, and review token/latency/cost before any sustained or production use. Do not treat
"the mocked tests pass" as equivalent to "the real integration works" — re-verify for real
before this capability is relied upon by a learner.

### RISK-012 update, 2026-10-26 (CHG-040 new image)

The new `organisation-service` image has a finding set identical to `learning-service` on the same
day (77 unique, 3 Critical, none unique to the new service). Two Criticals are the existing unfixed
Spring pair (`GHSA-pc63-qcmh-9cmg` XsltView, `GHSA-j9f9-w8pj-32f8` SSE fragments): the service uses
neither XSLT views nor server-rendered SSE fragments. The third, `CVE-2026-111497` in base-image
`brotli-libs` 1.2.0-r0, is newer than the last baseline; a fix (1.2.1-r0) was first observed
2026-10-24. No JSON API service here calls brotli directly. The new image upgrades it; every other
Alpine-based service image still carries 1.2.0-r0 until rebuilt with the same one-line `apk`
upgrade. RISK-012 remains OPEN; no suppression applied.

**Correction (same day):** the one-line `apk` upgrade of `brotli-libs` was attempted on the new image
and could not be built: `dl-cdn.alpinelinux.org` does not resolve from this machine (NXDOMAIN from
both the host and Docker; Docker Hub pulls still work). The edit was reverted, so NO image
currently has the fix and the earlier "the new image upgrades it" sentence above is superseded.
Pending: add `brotli-libs` to the `apk` upgrade line of every Alpine-based service Dockerfile and
rebuild once the Alpine CDN is reachable (CI runners are not affected by this local DNS issue).

## RISK-023 — Assessment Results Do Not Feed Concept-Level Progress (2026-10-26, found during CHG-041)

**Status:** OPEN. **Found by:** the Phase 6 scoped-progress end-to-end test, whose first draft
expected a marked assessment to produce concept progress and instead showed none.
**Fact:** `AssessmentMarked` events carry only `learnerId`, `assessmentId`, `attemptId`, `score`
and `maximumScore`. Learner Progress stores them as `ASSESSMENT_MARKED` evidence with a NULL
concept (all 17 such rows in the local database), and `concept_progress` is only computed from
evidence that has both a concept and a score. So assessment results currently never influence
concept progress, recommendations or any tutor view; only practice evidence does.
**Why it matters:** the Phase 4 exit narrative ("assess, collect evidence, interpret progress")
holds for evidence collection but not for interpretation of assessment evidence at concept level.
This is a contract gap between Assessment and Learner Progress, not a Phase 6 defect.
**Not fixed here:** an assessment can span several concepts through its questions, so the fix is a
design decision (per-question concept evidence versus a concept list on the event, and a versioned
event change per AGENTS.md section 34), which belongs to the owner. **Recommended next action:**
decide the event shape, then add per-item concept evidence with a contract test on both sides.

## RISK-024 — Learner Text Sent to a Cloud AI Provider (2026-10-30, CHG-045)

**Status:** OPEN, mitigated for development. **Fact:** with `AI_PROVIDER=gemini` (or `openai`), AI
prompts carry learner-written text (questions, explanations, practice attempts) to the provider.
Google's terms for the unpaid Gemini tier, at the time of writing, allow submitted content to be
used to improve Google's products. **Mitigation:** Ollama (local) is the default provider; cloud
fallback is off and needs an explicit `AI_FALLBACK_CLOUD_AUTHORIZED=true`; the free Gemini tier is
for development and test data only. The project owner confirmed (2026-10-30) that real learner
data will use a paid tier without that term or the local provider. **Also:** the Gemini key was
pasted into the development conversation; it is stored only in the gitignored `.env`, but must be
rotated in Google AI Studio before any further use.

### RISK-022 update, 2026-10-30

A real model has now answered through the full chain: Gemini (`gemini-3.5-flash-lite`,
`gemini-embedding-001@768`) for Explain, Simplify, Hint (levels 1-2), Guided Reasoning, explanation
feedback and practice generation, each about 2 s, all GROUNDED. Live testing found and fixed two
defects that fake providers could not reveal: echoed prompt markup and LaTeX/Markdown in answers.
RISK-022 is reduced for Gemini; the local Ollama path is recorded separately in CHG-045.

## RISK-025 — Relationship Projections in Two Services Can Lag or Diverge (2026-10-31, CHG-046/047)

**Status:** MITIGATED for local scope (2026-11-08, CHG-069; the measurement, replay and reconciliation parts
were delivered in Phase 7, CHG-054-060, and this entry had not been updated). In place: consumer-lag, dead-letter
and projection-agreement checks (`platform-ops-check.cjs`), a replay procedure in the operations runbook,
and now scheduled checking (`--watch`) that records an alert line when a dead-letter topic grows or any check
fails. **Residual:** nothing pages a person (no Prometheus/Grafana until a pilot needs it); the coaching
projections still differ on the local stack (progress 67, learning 55) and that is attributed to pre-CHG-043
facts but has not been reconciled row by row; `education.laboratory.events.dlt` holds 1 record from 2026-11-05
(`InvalidEvidenceEventException` in learner-progress, headers read only, probably a development-time contract
mismatch, cause unconfirmed). **Fact:** educator access is now decided from Kafka-fed projections in two
services: Learner Progress (who may view progress) and Learning (who may assign). Each consumes the
same Organisation facts independently, so a revocation (`MembershipEnded`,
`CoachRelationshipEnded`) takes effect at different moments in each, and a dead-lettered fact
leaves that service's projection wrong until it is replayed. Observed on 2026-10-31: Learning's
first replay dead-lettered the pre-CHG-043 coaching facts, so the two projections differ for old
local test data. **Mitigations in place:** default deny; ended rows are never reactivated;
coaching expiry is also checked at read time; organisation facts are keyed by organisation so a
revocation cannot overtake the grant; invalid facts go to a DLT with metrics
(`*.access.events.dead.letter.*`). **Missing (security doc 38-39):** projection-lag measurement and
alerting, a DLT replay procedure, and a reconciliation check between the two projections.
**Recommended next action:** add lag and DLT alerts in Phase 7 (operational maturity) and a
documented replay runbook before any real school or tutor data is used.

### RISK-023 update, 2026-11-03: CLOSED (CHG-049 verified)

The "design decision" was already made in docs/platform/09: `AssessmentMarked` documents
`conceptResults`. Learning now publishes it and Learner Progress records concept-level evidence
from it, idempotently and only after validating that the breakdown matches the official mark.
CHG-049 verification passed (evidence register, 2026-11-03), so RISK-023 is CLOSED. Historical
events keep attempt-level evidence only.

### RISK-024 update, 2026-11-03: ACCEPTED by the owner

The owner will not rotate the exposed free-tier Gemini key (CHG-050 item 7). Residual risk:
someone with the conversation history could use the key against the owner's free quota. No
learner data is exposed by the key itself. Mitigation stands: Ollama default, cloud fallback off,
key only in the gitignored `.env`. Rotation remains recommended.

### RISK-012 update, 2026-11-05 (CHG-059)

`brotli-libs` is fixed in every Java image; the Alpine repository resolved again. Representative image
`notification-service` after rebuild: Critical 2, High 12. Reviewed: the 2 Criticals are unchanged and
not applicable (`GHSA-pc63-qcmh-9cmg` needs `XsltView`; `GHSA-j9f9-w8pj-32f8` needs SSE view
fragments; neither is used). Still open, each with a fix available: `zlib` 1.3.2-r1 (add to the `apk`
line), `openjdk` 21.0.12 (needs a new pinned base image), `httpcore5` 5.4.3, `snappy-java` 1.1.10.9,
`lz4-java` 1.11.4 (transitive: confirm with `mvn dependency:tree`, then override). `sqlite-libs`
findings have no fix yet. The frontend and ai-service images were not scanned in this pass. No
suppression applied. RISK-012 remains OPEN.

### RISK-012 update, 2026-11-09 (CHG-070)

All previously unscanned images (`laboratory-service`, `frontend`, `ai-service`) were scanned with Grype
and every fixable Critical across all stacks plus every fixable High in `frontend` and the Java stack
were remediated and verified:
- **Java stack (13 services, representative `laboratory-service`):** repinned to
  `eclipse-temurin:21.0.13_9-jre-alpine@sha256:ac05c3c42b7c2f1a52c9bd52f01041fa1958231b15ebeae7420429cbc5baf474`,
  upgraded `zlib=1.4-r0`, and overrode transitive `httpcore5`/`httpcore5-h2 5.4.3`, `snappy-java 1.1.10.9`
  and `at.yawk.lz4:lz4-java 1.11.4`. Findings dropped from 66 (3 Critical, 13 High) to **42 (2 Critical,
  4 High)**: only the 2 already-reviewed unreachable `spring-webmvc` findings (no upstream fix) and 4
  unfixed `sqlite-libs` findings (pulled in by Alpine `gpg`, unused by Java services) remain.
- **`frontend`:** upgraded `next` to `16.4.1` (closing `RISK-021`), repinned runtime stage to `node v24.22.2`
  (`node:24-alpine@sha256:a34ab6d7f6f4813f4d0c5469d74685604b962fbdbf5793a7bc7b4998ecb867c8`), upgraded
  `zlib=1.4-r0`, and removed unused `npm`/`yarn` from the standalone runtime stage. Findings dropped from
  72 (4 Critical, 25 High) to **3 (0 Critical, 0 High, 3 Medium)**.
- **`ai-service`:** repinned to `python:3.12-slim` (`3.12.16`) and upgraded `pyjwt` to `2.14.0`. Findings
  dropped from 229 (2 Critical, 75 High) to **211 (0 Critical, 68 High)**.
- **Disposition:** RISK-012 is **MITIGATED for dependency/image vulnerabilities in local scope** (0 fixable
  Criticals across the entire platform; 0 fixable Highs in `frontend` and Java services). It remains OPEN
  only for its broader CI/CD and Checkstyle enforcement items and unfixed upstream Debian/Alpine base-image
  advisories.

### RISK-025 update, 2026-11-05 (CHG-059)

Lag, dead-letter and projection-agreement measurement now exist as an on-demand check with a replay
runbook. First run: lag 0 for all groups, no stale outbox rows, enrolment and teaching projections
equal, coaching 37 vs 25 (the known pre-CHG-043 history). Automatic alerting is still missing, so
RISK-025 stays OPEN until a scheduled check or alert exists.

## RISK-026 — Secrets Travel in Kafka Events (2026-11-05, found during CHG-060)

**Status:** MITIGATED (2026-11-08, CHG-067 and CHG-068; browser follow-up CHG-077 on 2026-11-19);
residual risk accepted for local scope. Passwords (generated or admin-supplied) no longer travel in Kafka,
and `education.notification.events` now keeps records for one hour instead of 7 days. The admin-created-user
welcome-email -> reset-code -> new-password -> sign-in journey passed in desktop and mobile Chromium on the
local stack (CHG-077). **Residual:** sign-in and reset codes still travel in Kafka for up to an hour
(they expire in 5 minutes). **Original finding:** Authentication previously put sign-in codes, reset codes,
and an admin-created user's plain `temporaryPassword` in `education.notification.events`. CHG-067 removed
the password. The remaining codes are readable by anyone with Kafka access during topic retention, although
they expire after 5 minutes. **Mitigations:** Kafka is private; notification-service neither
stores nor logs them. **Recommended next action:** before any real pilot consider keeping codes out of Kafka
entirely and verify the replacement delivery design with a real provider.

## RISK-027 — No Qualified Scientific Reviewer Identified (2026-11-05, CHG-061)

**Status:** OPEN. **Fact:** Phase 8's exit criterion (roadmap 107) needs a scientifically validated
experiment, and AGENTS.md 23 and 55 need scientific and educational validation before publication. No
reviewer has been named. The model's reference values were calculated from textbook chemistry by the
implementing agent, so they are not independent validation (AGENTS.md 56). **Impact:** the software can
be finished, but no learner can use an experiment and Phase 8 cannot close. **Mitigation:** the service
refuses to skip governance steps, no learner route reaches a draft, and no version has been advanced.
**Recommended next action:** the owner names a qualified chemistry teacher or scientist, then gives
that person `LABORATORY:REVIEW`. Publishing stays with a separately granted `LABORATORY:PUBLISH`.

**2026-11-19 update:** The owner paused Laboratory work for later. A source-based preparatory audit
(`docs/virtual-laboratory/12-source-based-pre-review-audit.md`) recalculated the ideal-model values
and flagged the missing flame-test reference table, unspecified hydrochloric-acid concentration,
contamination simplification, ideal heat loss and AI wording for qualified review. It is not a
substitute for that review. RISK-027 remains OPEN; all three drafts remain unreviewed in the record.

## RISK-028 — No Chemistry Curriculum Exists, So Practical Evidence Relates to No Concept (2026-11-06)

**Status:** MITIGATED for starter/software scope (2026-11-09, CHG-071); educational review of concept wording remains paired with `RISK-027`.
**Fact (original):** `knowledge_schema` held one published subject, Mathematics, plus an archived
"Mathematics Foundations" starter and 20 archived `Science E2E` subjects left behind by Playwright runs.
There was no Chemistry subject, topic or concept, so experiment versions carried an empty `concept_ids`.
**Mitigation (CHG-071):** `knowledge-service` (`starter-catalogue.sql` + `StarterCatalogueInitializer`) now seeds a curated `Chemistry Foundations` subject (`20000000-0000-0000-0000-000000000002`, code `CHEM-FOUNDATIONS`), topic `Acids, bases and quantitative analysis` (`30000000-0000-0000-0000-000000000101`), three child concepts (`Acid-base titration` `30000000-0000-0000-0000-000000000102`, `Flame tests for metal ions` `30000000-0000-0000-0000-000000000103`, `Temperature change in neutralisation` `30000000-0000-0000-0000-000000000104`), learning outcomes (`105`–`107`), and a `RELATED_TO` relationship (`108`), and emits `ConceptPublished` outbox facts via `PublicationBackfillService`. `laboratory-service` (`V7__curriculum_concepts_and_notebook.sql`) links the three draft experiment versions (`60000000-0000-0000-0000-000000000101`..`103`) to those three concepts while keeping `status = 'DRAFT'` (`AGENTS.md` §23). Catalogue filtering by `subject`, `conceptId`, and `q` (`LAB-SR-008`) and concept links on `/laboratory` and `/laboratory/attempts/[id]` (`LAB-SR-005`) are now live.
**Residual:** the human educational reviewer (`RISK-027`) still confirms the concept descriptions, outcomes, and mappings before any experiment version is published (`docs/virtual-laboratory/11-experiment-readiness-records.md`).

## RISK-029 — The Default Local Model Makes Chemistry Errors (2026-11-06, CHG-065)

**Status:** OPEN. **Fact:** the default model, `qwen3:1.7b`, was probed live on the Laboratory explanation.
It said phenolphthalein "changes color from pink to colorless at the endpoint" (the reverse of this
titration), called the calculation a "dilution formula", and in one version gave two different results for
the same data. A code check now removes invented numbers, but **nothing checks the words**. **Impact:** an
assistant on a science bench can state wrong science fluently, which matters more here than in reading help
because it sits beside a validated result and may borrow its authority. Only reviewers can reach it today,
as nothing is published. **Mitigations:** the panel says it can make mistakes and that it is not a marker;
the model decides no outcome; `LABORATORY_AI_ENABLED=false` removes it. **Recommended next action:** the
reviewer judges real answers before first publication. Unless they accept them, publish with the assistant
off, or use a stronger model, remembering that a cloud model needs the data-handling decision already
recorded for learner data.

## RISK-030 — Demo Account Password Written to Authentication Startup Logs (2026-11-19, CHG-079)

**Status:** RESOLVED for future non-production provisioning logs. **Fact:**
`DemoDataInitializer` logged its development seed password when it created the ADMIN and USER
demo accounts. The initializer is excluded from the production profile, but credentials in logs
still violate the platform security architecture. A captured-output test reproduced the leak
before CHG-079 and passed after the password field was removed. **Residual:** historical local
logs may still contain the public development password; this change does not purge them or alter
the seeded credential. Recheck if demo account provisioning or logging changes.

## RISK-031 — Kafka Basic Health Misses Consumer-Group Coordinator Stall (2026-12-18, CHG-082)

**Continuation, 2026-12-18:** One isolated Progress consumer held two published `ResourceAccessed` records on a Knowledge partition while other projections advanced. Restarting only `education-impl-progress` advanced the committed offset from 2 to 4 and cleared lag. Cause and automatic recovery remain unverified. The ops checker now flags unknown lag and sustained nonzero lag; manual recovery does not close this risk.

**Controlled outage result, 2026-12-18:** Stopping and restarting only the isolated Kafka broker produced temporary Progress rebalancing and Knowledge-topic lag. Progress cleared it without a consumer restart; AI and Notification reassigned. A subsequent real admin OTP/account setup journey passed desktop/mobile 6/6, and the final operational check passed with all checked groups at zero lag and no DLT/outbox/delivery failures. The original coordinator-only stall was not reproduced or explained, so this risk remains OPEN.

**Status:** OPEN. **Observed:** The isolated `education-impl` broker answered its topic listing and
broker API health probe, while `kafka-consumer-groups --describe --group notification-service-group`
timed out finding the coordinator. Authentication generated a sign-in OTP, but Mailpit received no
message. Restarting only that isolated broker restored group assignments and the subsequent real
admin OTP browser journey passed on desktop and mobile. The AI service had also waited indefinitely
for a coordinator during startup; a bounded startup timeout now prevents its HTTP readiness from
hanging, but does not itself restore indexing consumption. **Impact:** health dashboards may show a
green broker or AI HTTP service while event delivery is stalled. The AI group rejoined after its
isolated restart and showed zero lag on all three knowledge partitions. **Next:** inspect outbox age
and AI indexing outcome, and add an operational coordinator
or end-to-end delivery signal before claiming Phase A cross-service readiness.

**2026-12-20 distinction:** A later OTP timeout had a separate confirmed cause: the selected-service Compose start omitted Mailpit. CHG-088 makes the isolated Notification service start Mailpit and a fresh OTP browser journey passed after a controlled Mailpit stop/start. The platform ops checker also confirmed real consumer assignments and lag. Neither result reproduces or explains the earlier coordinator-only stall; RISK-031 stays OPEN.

## RISK-032 — User-role revocation can remove final super-admin grant (2026-12-19)

**Status:** MITIGATED AND BOUNDED RUNTIME VERIFIED; broader role lifecycle remains open. `UserRoleService.deleteById` rejects deletion of every `SUPER_ADMIN` user grant, so concurrent generic revocations cannot remove the final grant or caller's own grant. A disposable live browser journey observed HTTP 403 for that deletion and HTTP 401 for a token after its custom role was revoked; focused Auth tests passed 31/31. The `/admin` BFF now exposes confirmed ordinary role assignment/revocation but excludes `SUPER_ADMIN` and baseline `USER` grants. **Remaining:** design an explicit controlled transfer if super-admin demotion is required; verify Audit persistence and cross-service access effects for other role changes. CHG-083/084 record the bounded mitigation.

## RISK-033 — Development host disk exhaustion can corrupt Docker build output (2026-12-20)

**Status:** OPEN, immediate incident recovered. C: reached zero free bytes during a parallel Docker image build. The Docker daemon returned I/O errors and the first frontend image contained a zero-byte `/app/package.json`, causing startup failure. Cleaning the reproducible local npm cache recovered 8.35 GB; a no-cache frontend rebuild produced a valid 650-byte package manifest and the isolated stack became healthy without deleting volumes. **Impact:** renewed disk pressure can interrupt tests and damage disposable image layers. **Next:** monitor free host space before builds, prune unused isolated build cache when safe, and avoid simultaneous image builds near capacity. Do not treat a successful build exit alone as image integrity proof after a disk-full event.

**CHG-096 recurrence, 2026-12-21** — Concurrent image export and Maven packaging exhausted C: again. Docker Desktop logged an engine failure writing init.log. Six untracked service build JARs were removed, the failed Docker engine was restarted and Audit clean verify passed. Free space remained below 1 GB after recovery. Check available space before builds and avoid overlapping image export and Maven packaging on this host. No volumes were reset.

## RISK-034 — Gateway may retain unavailable Auth route after service replacement (2026-12-20)

**Status:** OPEN, isolated runtime recovered. After rebuilding and replacing Authentication, both Auth health and its Eureka entry were UP, and the Gateway container could fetch Auth health directly. Gateway still returned 503 for login/OTP requests in two browser attempts. Restarting only `education-impl-gateway` restored the admin OTP and account-edit journey, which then passed 1/1; the later audit UI desktop/mobile journeys passed too. **Impact:** an Auth rolling replacement may leave sign-in unavailable beyond Auth readiness. **Next:** reproduce with a controlled isolated replacement while tracing Gateway load-balancer discovery state and requests; add a recovery assertion to deployment verification. No production root cause or automatic recovery claim is established.

## RISK-035 — Intermittent Authentication response timeout in expanded admin journey (2026-12-21)

**Status:** OPEN. During the expanded desktop admin regression, Gateway accepted a POST to reactivate a disposable account, timed out reading Auth, and returned 503; the same request did not produce a successful response. Auth health checks remained successful. The test then stopped before role deletion. A separate focused role-deletion journey passed desktop and mobile, so this is an intermittent runtime issue in the longer workflow, with root cause not established. **Impact:** account administration may intermittently fail despite green container health. **Next:** repeat a bounded account status transition while collecting Auth request timing, PostgreSQL waits, Gateway read timeout and host resource metrics; distinguish service latency from a host pause before changing timeout settings.
