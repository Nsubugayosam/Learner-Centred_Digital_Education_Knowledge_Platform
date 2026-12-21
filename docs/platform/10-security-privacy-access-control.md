# SECURITY, PRIVACY & ACCESS CONTROL ARCHITECTURE

## Learner-Centred Digital Education and Knowledge Platform

**Document:** Security, Privacy & Access Control Architecture  
**Version:** 1.0  
**Status:** Architecture Baseline  
**Parent Documents:** System Architecture Document; Detailed Service & Module Design; Data Architecture & Database Design; API & Integration Design; Event-Driven Architecture & Kafka Event Contracts  
**Primary Security Model:** Authentication + RBAC + Relationship Scope + Context + Entitlement  
**Primary Identity Service:** Authentication Service  
**Architecture Style:** Zero-trust-oriented, least-privilege, domain-owned authorisation  
**Future Integrated Domain:** Virtual Laboratory

> Deployment alignment (CHG-019, owner-approved 2026-10-16): Curriculum and Library are
> separate modules of `knowledge-service`; Assessment is a module of `learning-service`.
> Domain authority and requirement IDs are unchanged. See [ADR 0002](../adr/0002-consolidate-knowledge-and-assessment.md).

---

# 1. Purpose

This document defines the security, privacy and access-control architecture for the Learner-Centred Digital Education and Knowledge Platform.

It establishes how the platform protects:

- learner identities;
- educational records;
- organisation data;
- tutor and coach relationships;
- assessment information;
- learning evidence;
- AI interactions;
- subscriptions and entitlements;
- analytics;
- audit records;
- future Virtual Laboratory activity.

It defines:

- authentication;
- authorisation;
- RBAC;
- relationship-based access control;
- context-based access;
- entitlement enforcement;
- tenant and organisation isolation;
- learner privacy;
- educator visibility;
- parent/guardian access;
- service-to-service security;
- Kafka security;
- database security;
- file/object-storage security;
- API security;
- logging and audit security;
- AI privacy;
- security-sensitive event handling;
- future laboratory security.

The core principle is:

> **Access must be explicitly justified by identity, permission, relationship, context and entitlement rather than assumed from a user's role alone.**

---

# 2. Security Objectives

The security architecture aims to protect:

## Confidentiality

Only authorised users and services should access protected information.

## Integrity

Educational and business records must not be modified by unauthorised users or services.

## Availability

Core learning functionality should remain available and resilient.

## Accountability

Important security-sensitive actions must be traceable.

## Privacy

Learner data should only be used and disclosed for legitimate authorised purposes.

## Least Privilege

Users and services receive only the access required for their legitimate function.

---

# 3. Learner-Centred Security Principle

The platform is learner-centred.

This creates an important security rule:

```text id="sec1"
Learner
  ≠
Property of School
```

A learner may simultaneously have:

```text id="sec2"
School Membership
Coaching Relationship
Study Group
Independent Learning
```

Each context must have its own access boundaries.

A school must not automatically gain access to all unrelated personal learning.

A tutor must not automatically gain access to all subjects.

A study group must not automatically access private assessment records.

---

# 4. Security Model

The platform uses multiple dimensions of access control.

Conceptually:

```text id="sec3"
Authentication
     +
Role
     +
Permission
     +
Relationship
     +
Context
     +
Entitlement
     ↓
Access Decision
```

Not every operation requires every dimension.

For example:

### Public curriculum browsing

May require:

```text id="sec4"
Authentication
or public access policy
```

### Teacher viewing learner progress

May require:

```text id="sec5"
Authentication
+
PROGRESS:VIEW permission
+
Teacher/Learner relationship
+
Organisation context
```

### Learner using Virtual Laboratory

May require:

```text id="sec6"
Authentication
+
LABORATORY:START
+
Experiment access
+
VIRTUAL_LAB entitlement
```

---

# 5. Authentication vs Authorisation

These concepts must remain distinct.

## Authentication

Answers:

> **Who are you?**

Owned by:

```text id="sec7"
authentication-service
```

## Authorisation

Answers:

> **Are you allowed to perform this action on this resource in this context?**

Authorisation is enforced by the owning business service.

---

# 6. Identity Architecture

Authentication Service owns:

- users;
- credentials;
- account lifecycle;
- sessions;
- tokens;
- roles;
- permissions;
- authentication security state.

It does not own:

- learner profile;
- school enrolment;
- tutor relationship;
- learning progress;
- assessment results;
- subscription entitlements.

---

# 7. User vs Learner

The platform must preserve:

```text id="sec8"
User
  ≠
Learner
```

A user may be:

- administrator;
- teacher;
- tutor;
- content manager;
- parent/guardian;
- learner.

A Learner Profile references a platform user where appropriate.

---

# 8. Authentication Methods

The exact authentication methods may evolve.

The platform should support secure authentication through mechanisms such as:

- username/password;
- email/password;
- phone/password where appropriate;
- single sign-on for institutional customers;
- multi-factor authentication for high-risk accounts;
- future federated identity providers.

The final mechanism should be selected based on product and deployment needs.

---

# 9. Password Security

Where passwords are used:

- passwords must never be stored in plaintext;
- strong password hashing must be used;
- unique salts must be applied;
- password-reset tokens must expire;
- reset tokens must be single use;
- credentials must not appear in logs.

---

# 10. Session / Token Security

Authentication may use secure session or token-based mechanisms.

Tokens should:

- expire;
- be revocable where architecture permits;
- contain minimum necessary claims;
- avoid unnecessary personal data;
- be protected in transit and storage.

---

# 11. Token Claims

A token may contain:

```text id="sec9"
userId
roles
permissions
sessionId
issuedAt
expiresAt
```

It should not normally contain:

- full learner profile;
- all school memberships;
- entire entitlement catalogue;
- full learning history.

Those can change independently and may require current domain checks.

---

# 12. Role-Based Access Control

The platform uses RBAC as a baseline.

Potential roles:

```text id="sec10"
SUPER_ADMIN
PLATFORM_ADMIN
EDUCATION_ADMIN
ORGANISATION_ADMIN
TEACHER
TUTOR
COACH
LEARNER
CONTENT_MANAGER
PARENT_GUARDIAN
```

The exact catalogue may evolve.

---

# 13. Permission Model

Permissions should use a predictable form:

```text id="sec11"
RESOURCE:ACTION
```

Examples:

```text id="sec12"
LEARNER:VIEW
LEARNER:EDIT_SELF
ORGANISATION:VIEW
ORGANISATION:MANAGE
LIBRARY:READ
LIBRARY:MANAGE
LEARNING:PARTICIPATE
LEARNING:ASSIGN
ASSESSMENT:CREATE
ASSESSMENT:MARK
ASSESSMENT:VIEW_RESULT
PROGRESS:VIEW
PROGRESS:OBSERVE
LABORATORY:START
LABORATORY:AUTHOR
LABORATORY:REVIEW
LABORATORY:PUBLISH
AUDIT:VIEW
```

---

# 14. Why RBAC Alone Is Not Enough

This must not be true:

```text id="sec13"
role = TEACHER
      ↓
Access every learner
```

Instead:

```text id="sec14"
role = TEACHER
      +
relationship to learner
      +
appropriate permission
      ↓
Scoped access
```

---

# 15. Relationship-Based Access Control

The platform must enforce explicit educational relationships.

Potential relationships include:

- organisation membership;
- learner enrolment;
- educator assignment;
- coaching relationship;
- parent/guardian relationship;
- study-group membership.

These relationships define scope.

---

# 16. Teacher Access Model

A teacher may access learner information only where an authorised relationship exists.

Example:

```text id="sec15"
Teacher
  ↓
Organisation
  ↓
Class / Subject Assignment
  ↓
Learner
```

The teacher's access should be limited to relevant educational scope.

---

# 17. Tutor / Coach Access Model

A tutor may have a direct relationship:

```text id="sec16"
Tutor
  ↓
Coach Relationship
  ↓
Learner
```

The relationship may be scoped by:

- subject;
- topic;
- programme;
- duration;
- permission.

---

# 18. Example Tutor Scope

```text id="sec17"
Coach Relationship
Subject = Mathematics
```

May allow:

- mathematics learning activities;
- relevant mathematics progress;
- mathematics feedback.

May deny:

- private Biology learning;
- unrelated school disciplinary information;
- unrelated personal assessment records.

---

# 19. Organisation Access

Organisation access should be based on explicit:

```text id="sec18"
organisation_id
```

context where relevant.

A user belonging to Organisation A must not automatically access Organisation B.

---

# 20. No Universal School Context

The platform must not rely on:

```text id="sec19"
current_school_id
```

as the global security context.

A learner may have:

- more than one organisation;
- no organisation;
- independent learning;
- private coaching.

Security must therefore be context-specific.

---

# 21. Multi-Context Access

A learner may simultaneously have:

```text id="sec20"
School A
Tutor B
Holiday Programme C
Independent Study
```

The access-control engine must evaluate the context for each request.

---

# 22. Learner Self-Access

A learner should normally be allowed to access appropriate data associated with their own learner profile.

Example:

```text id="sec21"
Authenticated user
    ↓
linked learner_id
    ↓
Access own learner information
```

However, some institutional or restricted records may still require policy-specific treatment.

---

# 23. Self vs Institutional Data

The platform must distinguish:

### Learner-owned/personal context

Examples:

- personal notes;
- independent study activities;
- personal goals.

### Organisation-context data

Examples:

- school enrolment;
- institutional assessment;
- class assignment;
- school-specific records.

Access rules may differ.

---

# 24. Parent / Guardian Access

Parent or guardian access must not be assumed automatically.

It should require an explicit authorised relationship.

Conceptually:

```text id="sec22"
Parent/Guardian
     ↓
Verified Relationship
     ↓
Learner
```

Access may be limited to:

- selected progress information;
- notifications;
- subscription/payment information;
- organisation-related information where permitted.

---

# 25. Parent Access Scope

A parent/guardian should not automatically receive:

- private learner notes;
- AI conversations;
- all personal reflections;
- all tutor communications;

unless product policy explicitly authorises it.

---

# 26. Age and Consent Considerations

Learner privacy requirements may vary depending on:

- learner age;
- jurisdiction;
- institutional policy;
- guardian responsibility;
- educational context.

The architecture should support configurable access policies rather than hardcoding one global assumption.

---

# 27. Study Group Access

Study-group membership allows access only to group resources and interactions intended for that group.

A study group must not automatically expose:

- learner progress;
- assessment results;
- private notes;
- personal coaching information.

---

# 28. Subscription vs Permission

Commercial entitlement must remain distinct from authorisation.

Example:

```text id="sec23"
Permission:
LABORATORY:START

Entitlement:
VIRTUAL_LAB
```

Both may be required.

---

# 29. Subscription Access Rule

A valid subscription does not grant administrative authority.

Example:

```text id="sec24"
VIRTUAL_LAB entitlement
      ≠
LABORATORY:PUBLISH
```

A learner may use the laboratory without being allowed to author or publish experiments.

---

# 30. Entitlement Resolution

A user may receive entitlement from:

- personal subscription;
- parent-paid subscription;
- organisation subscription;
- trial;
- promotional grant;
- administrative grant.

The exact resolution strategy should be defined in the Subscription & Entitlement Design.

---

# 31. Backend Enforcement

Security must be enforced by backend services.

This is prohibited:

```text id="sec25"
Frontend hides button
      ↓
Assume user cannot call endpoint
```

The backend must independently verify access.

---

# 32. API Gateway Security

The API Gateway should enforce common controls such as:

- authentication requirement;
- token validation;
- rate limiting;
- basic request filtering;
- request-size limits;
- CORS policy;
- correlation IDs.

The Gateway should not be the only authorisation layer.

---

# 33. Service-Level Authorisation

Every business service must enforce access to the resources it owns.

Example:

```text id="sec26"
GET /progress/learners/L123
```

Learner Progress Service must check whether the requesting user may access Learner L123.

---

# 34. Defence in Depth

Security should use multiple layers:

```text id="sec27"
Client Security
   ↓
Gateway Security
   ↓
Service Authorisation
   ↓
Database Permissions
   ↓
Audit / Monitoring
```

No single layer should be considered sufficient by itself.

---

# 35. Organisation Isolation

Organisation-owned records should include or derive an organisation context.

Example:

```text id="sec28"
organisation_id
```

Queries should be scoped appropriately.

---

# 36. Cross-Organisation Requests

A request from an Organisation A administrator for Organisation B data should be denied unless an explicit platform-level role permits it.

---

# 37. Local Projection Security

Services may use Kafka-fed relationship projections to enforce access locally.

Example:

```text id="sec29"
Organisation Service
       ↓
EducatorAssigned
       ↓
Kafka
       ↓
Learner Progress
       ↓
educator_assignment_projection
```

---

# 38. Projection Staleness Risk

Relationship projections are eventually consistent.

Security-sensitive changes include:

```text id="sec30"
MembershipEnded
CoachRelationshipEnded
EducatorAssignmentEnded
EntitlementRevoked
PermissionRevoked
```

Consumers must process these promptly.

---

# 39. Security-Sensitive Projection Strategy

For high-risk operations, services may require stronger safeguards than relying only on stale projections.

Possible strategies include:

- shorter projection-lag thresholds;
- access-deny-on-stale policy;
- cached revocation list;
- token revocation;
- specific synchronous security validation where explicitly architected;
- short-lived access tokens.

The exact implementation should be chosen per threat model.

---

# 40. Default-Deny Principle

When access context is incomplete or ambiguous:

> **Deny access by default.**

Example:

```text id="sec31"
Teacher has role
but learner relationship cannot be confirmed
      ↓
Deny
```

---

# 41. Least Privilege

Users and services should receive only required privileges.

Examples:

- Library module in Knowledge Service should not update Assessment tables.
- Tutor should not manage organisation billing unless separately authorised.
- Learner should not publish curriculum.
- AI Service should not edit official grades.

---

# 42. Separation of Duties

Sensitive platform operations may require role separation.

Examples:

```text id="sec32"
Content Author
      ↓
Reviewer
      ↓
Publisher
```

Similarly:

```text id="sec33"
Experiment Author
      ↓
Scientific Reviewer
      ↓
Publisher
```

The same user may hold multiple permissions in smaller deployments, but the architecture should allow separation.

---

# 43. High-Privilege Roles

Roles such as:

```text id="sec34"
SUPER_ADMIN
PLATFORM_ADMIN
```

should be limited to a small number of authorised users.

Their actions should be strongly audited.

---

# 44. Multi-Factor Authentication

MFA should be considered for:

- platform administrators;
- organisation administrators;
- content publishers;
- users accessing highly sensitive functions.

The exact rollout may be phased.

---

# 45. Privilege Escalation Prevention

The system must prevent users from:

- assigning themselves roles;
- granting themselves permissions;
- adding themselves to organisations without authority;
- creating fake coach relationships;
- granting themselves subscriptions.

All such actions require appropriate authority.

---

# 46. Role Assignment Security

Role changes should require explicit permission such as:

```text id="sec35"
ROLE:ASSIGN
```

Role assignments should be audited.

---

# 47. Permission Changes

Permission-catalogue changes are platform-security operations.

They should be restricted to trusted administrators and audited.

---

# 48. Organisation Membership Security

Membership creation must verify:

- actor authority;
- target organisation;
- intended role;
- target user;
- membership rules.

---

# 49. Coaching Relationship Security

A coaching relationship should not become active merely because one party submits another user's ID.

Activation may require:

- learner confirmation;
- guardian confirmation where appropriate;
- organisation approval;
- invitation acceptance;
- administrative authorisation.

Exact workflow depends on product policy.

---

# 50. Coaching Relationship Expiry

Relationships should support:

```text id="sec36"
start_date
end_date
status
```

Expired relationships should no longer authorise access.

---

# 51. Assessment Security

Assessment access should consider:

- assessment status;
- learner assignment;
- organisation;
- opening/closing time;
- attempt rules;
- role;
- entitlement where applicable.

---

# 52. Assessment Authoring Security

Potential permissions:

```text id="sec37"
ASSESSMENT:CREATE
ASSESSMENT:EDIT
ASSESSMENT:PUBLISH
ASSESSMENT:MARK
ASSESSMENT:VIEW_RESULT
```

Publication may be more restricted than creation.

---

# 53. Assessment Result Security

Official assessment results are sensitive educational records.

They should only be visible to:

- learner;
- authorised educator;
- authorised organisation;
- parent/guardian where permitted;
- authorised administrator.

---

# 54. Learner Progress Security

Progress data may contain:

- learning gaps;
- concept strengths;
- recommendations;
- evidence history.

This can be sensitive.

Access must remain scoped.

---

# 55. Avoid Harmful Labels

Security and privacy also apply to interpretation.

The system should not expose permanent labels such as:

```text id="sec38"
weak learner
poor learner
smart learner
```

Progress views should remain evidence-based and contextual.

---

# 56. Personal Notes Security

Personal learner notes should be private by default.

Sharing may be explicit.

Possible sharing scopes:

```text id="sec39"
PRIVATE
SHARED_WITH_TEACHER
SHARED_WITH_COACH
SHARED_WITH_GROUP
```

The exact model can be introduced later.

---

# 57. AI Conversation Privacy

AI conversations may contain sensitive educational information.

The platform should treat them as protected learner data.

Access should be limited to:

- learner;
- authorised platform operations where necessary;
- specifically authorised educational contexts if policy permits.

---

# 58. AI Conversation Visibility

Teachers should not automatically see every AI conversation.

A learner asking privately:

> "I don't understand fractions"

should not automatically expose the full conversation to all educators.

Instead, derived learning evidence may be shared where appropriate.

---

# 59. AI Data Minimisation

AI Service should receive only context required for the task.

For example:

```text id="sec40"
Current concept
Current resource
Relevant learner evidence
```

rather than the learner's complete platform history.

---

# 60. AI Provider Security

If external AI providers are used, the platform must consider:

- what data leaves the platform;
- provider retention;
- encryption;
- data-processing agreements;
- permitted data categories;
- prompt logging;
- geographic/legal requirements.

The exact provider policy belongs to AI & RAG Architecture and deployment governance.

---

# 61. Prompt Injection Protection

RAG sources and user input may contain malicious instructions.

The AI architecture should distinguish:

```text id="sec41"
system instructions
trusted educational context
untrusted resource text
learner input
```

Retrieved content must not automatically override platform instructions.

---

# 62. AI Tool Access

If AI later receives tools/actions, permissions must be constrained.

The AI must not independently:

- publish assessments;
- change learner roles;
- alter subscription entitlements;
- modify official grades;
- modify simulation rules;

unless an explicitly authorised controlled workflow exists.

---

# 63. Virtual Laboratory Security

The future Laboratory introduces additional security concerns.

Access may require:

```text id="sec42"
Authentication
+
LABORATORY permission
+
experiment access
+
entitlement
```

---

# 64. Laboratory Author Permissions

Potential permissions:

```text id="sec43"
LABORATORY:AUTHOR
LABORATORY:EDIT
LABORATORY:REVIEW
LABORATORY:APPROVE
LABORATORY:PUBLISH
LABORATORY:ARCHIVE
```

These should not all automatically belong to one role.

---

# 65. Scientific Model Security

Scientific-model definitions are authoritative technical content.

Unauthorised users must not be able to modify:

- scientific formulas;
- reaction rules;
- simulation parameters;
- model assumptions;
- validated constants.

Changes should be versioned and audited.

---

# 66. Experiment Version Integrity

Published experiment versions should become immutable or tightly controlled.

If changed:

```text id="sec44"
Version 1
remains Version 1
```

A new version should normally be created.

Historical learner attempts must continue referencing the original version.

---

# 67. Client Trust Boundary

The browser must be considered an untrusted client.

Therefore the backend must not trust:

- learner ID supplied without verification;
- role supplied by client;
- score calculated by client;
- simulation completion declared by client;
- entitlement state stored in browser;
- organisation membership claimed by client.

---

# 68. Laboratory Client Trust

Where the browser performs responsive simulation/rendering, the backend must still own or validate important:

- experiment completion;
- evidence;
- assessment submission;
- authoritative configuration;
- scientific model version.

---

# 69. Offline Security

Future offline support introduces risks.

Offline packages may need:

- signed metadata;
- version information;
- expiry;
- integrity checks;
- controlled synchronisation.

Local devices should not become permanent trusted authorities.

---

# 70. Object Storage Security

Educational files may reside in object storage.

Access should be controlled.

Avoid exposing permanent public object URLs for protected materials.

Use mechanisms such as:

- signed URLs;
- time-limited access;
- protected proxy access;

depending on infrastructure.

---

# 71. Content Licensing Security

Library content may have different rights.

Possible classifications:

```text id="sec45"
PUBLIC
LICENSED
ORGANISATION_ONLY
INDIVIDUAL_ENTITLEMENT
RESTRICTED
```

Access must respect both:

- security permission;
- content rights.

---

# 72. File Upload Security

Uploaded files should be validated.

Potential controls include:

- file-type validation;
- size limits;
- malware scanning;
- extension validation;
- content-type validation;
- safe filename handling;
- object-storage isolation.

---

# 73. File Download Security

Before issuing access, verify:

- authenticated user;
- resource access rights;
- entitlement;
- organisation licence;
- content status.

---

# 74. Database Security

Each service should have database credentials restricted to its own schema.

Example:

```text id="sec46"
learning_service_db_user
     ↓
learning_schema
```

It must not have write access to:

```text id="sec47"
learning_schema
learner_progress_schema
```

---

# 75. Database Principle

The database must reinforce:

```text id="sec48"
No cross-schema direct application access
```

where practical through permissions.

---

# 76. Credential Management

Database credentials must:

- not be committed to source control;
- not be hardcoded;
- be injected securely at runtime;
- be rotated where required.

---

# 77. Secrets Management

Secrets include:

- database credentials;
- JWT signing keys;
- Kafka credentials;
- API provider keys;
- object-storage credentials;
- encryption keys.

Secrets should be managed using secure deployment configuration or a secrets manager.

---

# 78. Encryption in Transit

Production communication should use secure transport.

This includes:

```text id="sec49"
Browser ↔ Gateway
Gateway ↔ Services
Service ↔ Database
Service ↔ Kafka
Service ↔ Object Storage
Service ↔ External AI Provider
```

where supported and required.

---

# 79. Encryption at Rest

Sensitive production data should use encryption at rest through infrastructure controls where available.

This may include:

- database volumes;
- object storage;
- backups.

---

# 80. Kafka Security

Kafka should not be treated as a trusted open network.

Security should include:

- authentication;
- ACLs;
- transport encryption;
- restricted topic access;
- restricted consumer groups.

---

# 81. Kafka Producer Permissions

Example:

```text id="sec50"
learning-service / assessment module
```

should be allowed to publish to:

```text id="sec51"
education.assessment.events
```

but not arbitrarily publish to:

```text id="sec52"
education.identity.events
```

---

# 82. Kafka Consumer Permissions

Learner Progress may consume:

- Learning events;
- Assessment events;
- Laboratory events;

but does not necessarily need:

- every Audit event;
- every Authentication security event.

---

# 83. Event Data Minimisation

Events should contain only required data.

For example:

```text id="sec53"
AssessmentMarked
```

should not carry:

- home address;
- phone number;
- unrelated learner profile data.

---

# 84. Security-Sensitive Events

Events requiring particularly careful processing include:

```text id="sec54"
RoleChanged
PermissionRevoked
MembershipEnded
CoachRelationshipEnded
EntitlementRevoked
UserSuspended
```

These affect access.

---

# 85. Audit Architecture

Audit Service records significant activities.

Potential audit categories:

```text id="sec55"
SECURITY
ADMINISTRATION
CONTENT_GOVERNANCE
ACCESS_CONTROL
ASSESSMENT
SUBSCRIPTION
LABORATORY
```

---

# 86. Audit Event Structure

Conceptually:

```text id="sec56"
audit_event_id
event_type
actor_user_id
target_type
target_id
organisation_id
correlation_id
occurred_at
metadata
```

---

# 87. Audit Record Integrity

Audit records should be append-oriented.

Ordinary users should not be able to edit historical audit records.

---

# 88. Security Audit Examples

Audit:

- login failures;
- role assignments;
- permission changes;
- membership creation/termination;
- tutor relationship changes;
- entitlement changes;
- content publication;
- assessment publication;
- experiment publication;
- administrative overrides.

---

# 89. What Not to Audit Excessively

Do not create unnecessary audit noise for every:

- page scroll;
- mouse movement;
- trivial UI action.

Audit should focus on meaningful security or business actions.

---

# 90. Logging vs Audit

Logs answer:

> What happened technically?

Audit answers:

> Who performed a significant action affecting business/security state?

They are related but not identical.

---

# 91. Log Security

Logs must not expose:

- passwords;
- tokens;
- private keys;
- full authentication headers;
- sensitive AI conversations;
- unnecessary learner answers.

---

# 92. Correlation IDs

Security events should include correlation IDs where possible.

Example:

```text id="sec57"
Request
   ↓ correlationId
Gateway
   ↓
Organisation Service
   ↓
MembershipEnded
   ↓
Audit
```

---

# 93. Monitoring

Security monitoring should detect patterns such as:

- repeated login failures;
- unusual administrator activity;
- repeated access-denied attempts;
- excessive AI requests;
- abnormal download patterns;
- suspicious account role changes;
- unusual experiment-authoring changes.

---

# 94. Rate Limiting

Rate limits may be applied to:

- login;
- password reset;
- AI endpoints;
- search;
- file downloads;
- sensitive administrative endpoints.

---

# 95. Brute-Force Protection

Authentication should support protections such as:

- rate limiting;
- lockout/backoff;
- anomaly detection.

Exact thresholds should be configurable.

---

# 96. API Input Validation

Every service must validate:

- identifiers;
- lengths;
- formats;
- enums;
- ranges;
- business state.

Never trust client input because it passed through the Gateway.

---

# 97. Injection Protection

The platform must defend against:

- SQL injection;
- command injection;
- template injection;
- prompt injection;
- path traversal;
- unsafe file handling.

Use parameterised database access and safe frameworks.

---

# 98. XSS Protection

User-generated content such as:

- notes;
- comments;
- reflections;
- AI output;

must be safely rendered.

Unsafe HTML should not be trusted by default.

---

# 99. CSRF Protection

If browser authentication uses cookies, CSRF controls should be implemented appropriately.

If bearer tokens are used, token-storage strategy must be carefully secured against XSS and leakage.

---

# 100. CORS

CORS configuration should allow only trusted application origins in production.

Avoid:

```text id="sec58"
Access-Control-Allow-Origin: *
```

for authenticated sensitive APIs unless there is a justified case.

---

# 101. Security Headers

The application should use appropriate browser security headers such as:

- Content-Security-Policy;
- Strict-Transport-Security;
- X-Content-Type-Options;
- Referrer-Policy;
- frame restrictions.

Exact configuration belongs to deployment/security implementation.

---

# 102. Resource Enumeration Protection

APIs must not allow users to access records merely by guessing IDs.

Example:

```text id="sec59"
GET /progress/learners/L124
```

must still perform authorisation.

Opaque IDs are helpful but are not a replacement for access checks.

---

# 103. Mass Assignment Protection

APIs must not bind unrestricted request fields directly into privileged entities.

A learner updating their profile should not be able to submit:

```json id="sec60"
{
  "role": "SUPER_ADMIN"
}
```

and have it accepted.

---

# 104. Over-Posting Protection

Use explicit request DTOs for sensitive operations.

Do not expose persistence entities directly.

---

# 105. Error Message Security

Error messages should provide enough information to users without exposing:

- stack traces;
- SQL;
- internal service names where unnecessary;
- credentials;
- secrets.

Example:

```text id="sec61"
Access denied
```

rather than:

```text id="sec62"
SELECT failed on organisation_schema.membership...
```

---

# 106. Privacy Architecture

Privacy is not only an access-control concern.

It also includes:

- collection limitation;
- purpose limitation;
- retention;
- transparency;
- deletion;
- export;
- sharing control.

---

# 107. Data Minimisation

Only collect data necessary for legitimate product capabilities.

Do not collect information merely because:

> It may be useful someday.

---

# 108. Purpose Limitation

Learner data collected for education should not automatically be used for unrelated purposes.

For example:

- assessment responses;
- private reflections;
- AI conversations;

should not silently become advertising or unrelated profiling data.

---

# 109. Learner History

A learner-centred platform may preserve learning continuity.

However, continuity must not mean:

> Every organisation can see the learner's complete history.

The data may persist while access remains restricted.

---

# 110. Contextual Privacy

Example:

```text id="sec63"
Independent Biology Study
```

should not automatically become visible to:

```text id="sec64"
School Mathematics Teacher
```

unless policy/consent provides that access.

---

# 111. Data Retention

Different data may have different retention policies.

Examples:

- account data;
- assessment submissions;
- learning activity;
- notifications;
- AI conversations;
- audit records;
- experiment attempts.

Retention should consider:

- educational need;
- legal requirements;
- privacy expectations;
- organisation policy.

---

# 112. Data Deletion

Deletion requests may be constrained by records that must be retained.

Possible outcomes include:

- deletion;
- anonymisation;
- restriction;
- retention under legitimate obligation.

Exact processes belong to Privacy Operations and legal policy.

---

# 113. Data Export

The architecture should allow future learner data export.

Export may include:

- learner profile;
- learning history;
- notes;
- progress information;
- assessments where permitted.

Exports must respect organisation and third-party rights.

---

# 114. Data Portability

Learner-centred architecture should reduce lock-in to one school.

The learner should retain an appropriate persistent learning identity when changing organisations.

---

# 115. Organisation Data Ownership

Schools and other organisations may own organisational records such as:

- enrolment;
- class assignment;
- institutional assessment.

This does not imply ownership of unrelated personal learner activity.

---

# 116. Analytics Privacy

Analytics should prefer:

- aggregation;
- pseudonymisation;
- minimum necessary identifiers;

where possible.

Operational learner-level analytics still require appropriate authorisation.

---

# 117. Reporting Privacy

Reports should not expose more learner data than needed.

Example:

A school-wide usage report may use aggregation instead of listing every individual learner.

---

# 118. Pseudonymisation

Analytics or research datasets may replace direct identifiers with pseudonymous identifiers where appropriate.

Pseudonymisation does not automatically make data anonymous.

---

# 119. Anonymisation

Where true anonymisation is required, re-identification risk must be considered.

Simply removing a name may not be sufficient.

---

# 120. Backup Security

Backups contain production information and must be protected.

Controls should include:

- restricted access;
- encryption where supported;
- retention policy;
- secure deletion;
- recovery testing.

---

# 121. Development Environment Privacy

Production learner data should not be casually copied into development environments.

Use:

- synthetic data;
- anonymised test data;
- dedicated test accounts.

---

# 122. Staging Environment Privacy

Staging should not automatically contain full production data.

If realistic datasets are required, anonymisation or carefully controlled copies should be used.

---

# 123. Secrets in Source Control

Never commit:

- passwords;
- API keys;
- JWT secrets;
- database credentials;
- encryption keys;
- Kafka passwords.

---

# 124. Security Configuration

Environment-specific configuration should be injected through secure deployment mechanisms.

Example:

```text id="sec65"
Development
Testing
Staging
Production
```

must have separate credentials.

---

# 125. Service-to-Service Identity

Even though business integration primarily uses Kafka, infrastructure components still need authenticated identities.

Each service should have:

- its own Kafka principal;
- its own database credential;
- its own object-storage identity where necessary.

Do not use one shared superuser credential for all services.

---

# 126. Service Account Principle

Example:

```text id="sec66"
learning-service
```

should use:

```text id="sec67"
learning-service Kafka identity
learning-service DB identity
```

not:

```text id="sec68"
global-platform-superuser
```

---

# 127. Search Index Security

Search indexes are derived but may still contain protected data.

Indexes must have access controls and should avoid indexing unnecessarily sensitive content.

---

# 128. RAG Index Security

Vector indexes may contain portions of educational or learner-related content.

RAG index design must ensure:

- source access rules;
- licence restrictions;
- tenant boundaries;
- learner privacy.

A user must not retrieve content they are not authorised to access simply because it exists in the vector store.

---

# 129. Retrieval-Time Authorisation

RAG retrieval should filter candidate sources according to the user's permitted context before supplying them to the AI model.

Conceptually:

```text id="sec69"
User Query
   ↓
Determine Access Context
   ↓
Retrieve Authorised Sources Only
   ↓
AI
```

---

# 130. AI Source Leakage Prevention

The AI must not expose restricted source content to an unauthorised learner.

For example:

```text id="sec70"
Teacher-only answer guide
```

must not become retrievable by learner-facing AI if the learner lacks access.

---

# 131. Assessment Answer Security

Official answer keys and marking schemes may require restricted access.

AI retrieval must honour those restrictions.

---

# 132. Examination Integrity

For active formal assessments, AI assistance may need to be restricted.

Possible policies:

```text id="sec71"
AI_ALLOWED
AI_HINTS_ONLY
AI_DISABLED
```

per assessment.

The exact policy is owned by Assessment.

---

# 133. Laboratory Assessment Integrity

A formal practical assessment may restrict:

- AI explanations;
- hints;
- reset actions;
- experiment retries.

The Laboratory and Assessment domains must respect the assessment policy.

---

# 134. Security Event Flow

Example:

```text id="sec72"
Coach Relationship Ended
       ↓
Organisation Service
       ↓
CoachRelationshipEnded
       ↓
Kafka
       ↓
Learning / Progress update projections
       ↓
Future requests denied
```

---

# 135. Immediate Revocation Considerations

Because Kafka is eventually consistent, highly sensitive access revocation may require short-lived access state or explicit revocation checks.

This must be analysed during implementation for:

- tutor relationship termination;
- employee/teacher offboarding;
- administrator suspension.

---

# 136. Account Suspension

When a user is suspended:

```text id="sec73"
Authentication denies new sessions
```

Existing sessions should be handled according to security policy.

The suspension should propagate through appropriate security mechanisms.

---

# 137. Security Incident Response

The platform should eventually define processes for:

- detecting incidents;
- containing access;
- revoking credentials;
- investigating audit records;
- notifying responsible parties;
- recovering systems.

Operational incident procedures belong to deployment/operations documentation.

---

# 138. Vulnerability Management

Dependencies should be monitored for known vulnerabilities.

This includes:

- Spring Boot libraries;
- Next.js packages;
- Python packages;
- Kafka clients;
- database drivers;
- container images.

---

# 139. Dependency Updates

Security updates should be applied through controlled testing and release processes.

Avoid leaving critical vulnerabilities unpatched simply to preserve old versions indefinitely.

---

# 140. Secure Development Lifecycle

Security should be part of development.

Include:

- code review;
- dependency scanning;
- secret scanning;
- static analysis;
- API security tests;
- authorisation tests;
- threat modelling for sensitive features.

---

# 141. Authorisation Tests

Tests should include cases such as:

```text id="sec74"
Teacher A cannot access Learner B from unrelated school.
```

```text id="sec75"
Coach may access Mathematics but not Biology when scope is Mathematics only.
```

```text id="sec76"
Independent learner can use learning without organisation membership.
```

```text id="sec77"
Expired coach relationship denies access.
```

---

# 142. Entitlement Tests

Examples:

```text id="sec78"
Learner with LABORATORY:START
but without VIRTUAL_LAB entitlement
→ denied
```

```text id="sec79"
Learner with entitlement
but missing permission
→ denied
```

---

# 143. RAG Security Tests

Examples:

- restricted teacher resource should not appear in learner retrieval;
- Organisation A content should not leak to Organisation B;
- expired content rights should remove retrieval access;
- private learner note should not enter another learner's context.

---

# 144. Kafka Security Tests

Verify:

- producer cannot publish to unauthorised domain topic;
- consumer cannot read unauthorised topic;
- invalid credentials rejected;
- revoked credentials stop access.

---

# 145. Database Security Tests

Verify:

```text id="sec80"
learning-service DB credential
```

cannot query:

```text id="sec81"
learning_schema
```

where database permissions enforce boundaries.

---

# 146. Object Storage Security Tests

Verify:

- expired signed URLs stop working;
- unauthorised learner cannot retrieve restricted book;
- archived resource cannot be downloaded where policy disallows it.

---

# 147. Audit Tests

Verify significant actions generate expected audit records.

Examples:

- role changed;
- assessment published;
- experiment published;
- entitlement revoked;
- membership ended.

---

# 148. Threat Model — External Attacker

Potential threats include:

- credential theft;
- brute force;
- API exploitation;
- injection;
- token theft;
- data scraping;
- denial of service.

Controls include:

- authentication;
- rate limiting;
- input validation;
- TLS;
- secure tokens;
- monitoring.

---

# 149. Threat Model — Over-Privileged Educator

A legitimate teacher or tutor may attempt to access unrelated learners.

Controls include:

- relationship-based checks;
- subject scope;
- organisation context;
- audit logging.

---

# 150. Threat Model — Malicious Learner

A learner may attempt to:

- view another learner's results;
- alter scores;
- bypass entitlements;
- submit fake simulation results;
- obtain answer keys.

Controls include:

- server-side ownership checks;
- authoritative assessment data;
- entitlement enforcement;
- secure content rights;
- laboratory validation.

---

# 151. Threat Model — Compromised Service

A compromised service should not automatically have access to every database schema or Kafka topic.

This is why:

- separate DB credentials;
- Kafka ACLs;
- service identities;

are important.

---

# 152. Threat Model — AI Data Leakage

AI may accidentally expose:

- restricted resources;
- private notes;
- assessment keys;
- another learner's context.

Controls include:

- authorised retrieval;
- context isolation;
- data minimisation;
- response evaluation;
- source filtering.

---

# 153. Threat Model — Content Provider

An authorised content provider may attempt to publish unsafe or incorrect content.

Controls include:

- content lifecycle;
- review;
- approval;
- publisher permissions;
- audit records.

---

# 154. Threat Model — Laboratory Author

An author may modify scientific behaviour improperly.

Controls include:

- scientific review;
- model versioning;
- publication permissions;
- immutable historical versions;
- audit trail.

---

# 155. Security Classification Matrix

Example:

| Data | Classification |
|---|---|
| Published curriculum | Public / Controlled |
| Public library metadata | Public |
| Licensed book content | Restricted |
| Learner profile | Personal |
| Learner progress | Sensitive Personal |
| Assessment result | Sensitive Personal |
| Authentication credential | Security Sensitive |
| Tutor relationship | Personal |
| Private note | Sensitive Personal |
| AI conversation | Sensitive Personal |
| Audit security record | Security Sensitive |
| Scientific model | Controlled |
| Subscription record | Personal / Commercial |

Final classification should be formalised during implementation.

---

# 156. Access Decision Example — Teacher

Request:

```text id="sec82"
GET /progress/learners/L123
```

Decision:

```text id="sec83"
Authenticated?
   ↓ yes

PROGRESS:VIEW?
   ↓ yes

Active educator assignment covering L123?
   ↓ yes

Requested context allowed?
   ↓ yes

Access Granted
```

---

# 157. Access Decision Example — Tutor

```text id="sec84"
Authenticated?
   ↓
TUTOR role?
   ↓
Active coach relationship?
   ↓
Requested subject within scope?
   ↓
PROGRESS:VIEW?
   ↓
Access
```

---

# 158. Access Decision Example — Independent Learner

```text id="sec85"
Authenticated user
   ↓
Linked learner profile
   ↓
Requests own learning data
   ↓
LEARNER:VIEW_SELF
   ↓
Access
```

No organisation relationship is required.

---

# 159. Access Decision Example — Virtual Laboratory

```text id="sec86"
Authenticated?
   ↓
Learner profile active?
   ↓
LABORATORY:START?
   ↓
VIRTUAL_LAB entitlement?
   ↓
Experiment published?
   ↓
Experiment accessible to learner?
   ↓
Access Granted
```

---

# 160. Security Architecture Summary

The platform security model is:

```text id="sec87"
                    Authentication
                          │
                          ▼
                    Platform User
                          │
                ┌─────────┼─────────┐
                ▼         ▼         ▼
              Role    Permission  Identity
                          │
                          ▼
                    Relationship
                          │
                ┌─────────┼─────────┐
                ▼         ▼         ▼
             School     Coach    Guardian
                │
                ▼
                      Context
                          │
                          ▼
                    Entitlement
                          │
                          ▼
                   Access Decision
```

Not every access path uses every element, but the model supports all of them.

---

# 161. Security Architectural Invariants

The following must remain true:

1. Authentication and authorisation are separate.
2. Role alone does not grant access to every learner.
3. Learner identity exists independently of organisation membership.
4. Organisation data is context-scoped.
5. Tutor access is explicitly relationship-scoped.
6. Parent access requires an authorised relationship.
7. Backend services enforce authorisation.
8. Permissions and entitlements are different.
9. Sensitive data is minimised in APIs and events.
10. Kafka topics use least-privilege access.
11. Services use separate database identities.
12. Cross-schema SQL remains prohibited.
13. AI retrieval respects source permissions.
14. AI conversations are not automatically educator-visible.
15. Official assessment results remain protected.
16. Laboratory scientific models are protected from unauthorised modification.
17. Client-supplied state is never automatically trusted.
18. Audit records preserve significant actions.
19. Default behaviour is deny when access cannot be justified.
20. Privacy boundaries follow the learner across changing learning contexts.

---

# 162. Final Security Principle

The platform must not use the security model:

> **"You are a teacher, therefore you can see learners."**

It must use:

> **"You are authenticated, you have the required permission, you have a valid educational relationship with this learner, the requested information is within that relationship's scope, and any required feature entitlement is active."**

Likewise, the platform must not assume:

> **"The school owns all learner activity."**

Instead:

> **The learner has a persistent identity, while each organisation, coach, tutor, guardian or group receives only the access required by its authorised relationship.**

The final security principle is:

```text id="sec88"
Verify Identity
      ↓
Verify Permission
      ↓
Verify Relationship
      ↓
Verify Context
      ↓
Verify Entitlement
      ↓
Allow Minimum Necessary Access
      ↓
Audit Significant Actions
```

Security, privacy and access control therefore protect the learner while still enabling schools, tutors, coaches, parents, organisations, AI capabilities, assessments and future laboratory experiences to work together safely.