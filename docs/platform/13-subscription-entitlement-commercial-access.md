# SUBSCRIPTION, ENTITLEMENT & COMMERCIAL ACCESS DESIGN

## Learner-Centred Digital Education and Knowledge Platform

**Document:** Subscription, Entitlement & Commercial Access Design  
**Version:** 1.0  
**Status:** Future-Phase Architecture / Not Initial Implementation Scope  
**Implementation Priority:** Deferred  
**Primary Purpose:** Define future commercial-access boundaries without influencing the first educational implementation  
**Related Domains:** Authentication, Learner, Organisation, Library, Learning, Assessment, AI, Analytics, Virtual Laboratory

---

# 1. IMPORTANT IMPLEMENTATION DISCLAIMER

This document defines a **future commercial architecture**.

It does **not** mean that subscription, billing, pricing, feature packaging or commercial entitlement infrastructure should be implemented during the first phase of platform development.

The immediate development priority is to solve the educational problems the platform was created to address.

The platform should first demonstrate that it can successfully support:

```text id="sub001"
Learner Identity
      ↓
Knowledge Discovery
      ↓
Educational Resources
      ↓
Learning
      ↓
Understanding
      ↓
Practice
      ↓
Assessment
      ↓
Feedback
      ↓
Revision
      ↓
Learning Evidence
      ↓
Learner Progress
      ↓
Next Learning Action
```

It should also prove important learning-context capabilities such as:

```text id="sub002"
Independent Learning
School Learning
Tutor / Coach Learning
Study Groups
AI-Assisted Learning
```

The Virtual Laboratory may also be substantially developed or completed before the commercial-access architecture described in this document becomes an implementation priority.

Therefore:

> **This document exists to prevent future commercial requirements from damaging the core architecture, not to make monetisation part of the first implementation.**

---

# 2. Why Document Commercial Architecture Now

Although commercial functionality is deferred, it is useful to define its architectural position early.

Without this foresight, future implementation may produce scattered logic such as:

```text id="sub003"
if schoolPaidForAI
if learnerIsPremium
if labSubscriptionActive
if organisationHasAnalytics
```

inside unrelated services.

That would create:

- duplicated logic;
- inconsistent feature access;
- poor maintainability;
- difficult pricing changes;
- service coupling.

Therefore this document defines the future boundary while explicitly deferring implementation.

---

# 3. Development Priority Principle

The platform should follow:

```text id="sub004"
Solve Educational Problem
        ↓
Validate Learning Experience
        ↓
Validate Learner Value
        ↓
Validate Educator Value
        ↓
Complete / Validate Major Capabilities
        ↓
Understand Real Customer Needs
        ↓
Design Commercial Packaging
        ↓
Implement Subscription / Entitlement
```

Not:

```text id="sub005"
Build Pricing System
      ↓
Build Billing
      ↓
Build Plans
      ↓
Then discover whether learners need the product
```

---

# 4. Commercial Architecture Must Not Drive Educational Architecture

Educational domains must remain valid even without payment infrastructure.

For example:

```text id="sub006"
Learning Service
```

should exist because learning is a core domain.

Not because:

```text id="sub007"
Plan A includes learning
```

Similarly:

```text id="sub008"
Laboratory Service
```

exists because practical learning is a domain.

Not because:

```text id="sub009"
Premium Plan includes Laboratory
```

Commercial access sits above capabilities.

It does not define them.

---

# 5. Future Commercial Model

The platform may eventually serve several customer types.

Potential future customers include:

```text id="sub010"
Individual Learner
Parent / Guardian
Private Tutor
Coach
Coaching Centre
School
Academy
Educational Organisation
Programme
```

The final commercial model should be based on actual validated usage.

---

# 6. Customer vs User

A customer and a user are different concepts.

Example:

```text id="sub011"
Parent
   ↓
Pays
   ↓
Learner Uses Platform
```

or:

```text id="sub012"
School
   ↓
Purchases Access
   ↓
Learners + Teachers Use Platform
```

Therefore:

```text id="sub013"
Customer
   ≠
User
```

---

# 7. Customer Account

Future commercial architecture may introduce:

```text id="sub014"
CustomerAccount
```

A Customer Account represents the person or organisation responsible for commercial access.

Potential customer types:

```text id="sub015"
INDIVIDUAL
GUARDIAN
TUTOR
ORGANISATION
```

---

# 8. Product Capability

The commercial system should reason about capabilities.

Conceptual capability codes may include:

```text id="sub016"
LIBRARY
LEARNING
PRACTICE
ASSESSMENT
AI_TUTOR
ADVANCED_PROGRESS
ANALYTICS
VIRTUAL_LAB
ADVANCED_REPORTING
```

These are examples only.

They are not final commercial packaging decisions.

---

# 9. Capability vs Service

A capability does not necessarily correspond to a microservice.

Example:

```text id="sub017"
PRACTICE
```

is a commercial capability.

But technically it belongs within:

```text id="sub018"
learning-service
```

Similarly:

```text id="sub019"
VIRTUAL_LAB
```

may correspond primarily to `laboratory-service`.

Commercial packaging must not redefine service boundaries.

---

# 10. Plan

A future Plan represents a commercial package.

Conceptually:

```text id="sub020"
Plan
├── Capability A
├── Capability B
└── Capability C
```

Possible future plan names might include:

```text id="sub021"
Basic
Individual
Coaching
Institutional
Advanced
```

These names are illustrative only.

The product team should not finalise them until actual customer behaviour is understood.

---

# 11. No Premature Pricing

This document intentionally does not define:

- prices;
- currencies;
- discounts;
- payment intervals;
- trial lengths;
- school licence prices;
- per-seat prices.

Those are commercial decisions that should follow product validation.

---

# 12. Entitlement

An Entitlement answers:

> **Which product capability may this customer use?**

Example:

```text id="sub022"
Customer Account
      ↓
Entitlement
      ↓
AI_TUTOR
```

or:

```text id="sub023"
Organisation
      ↓
Entitlement
      ↓
VIRTUAL_LAB
```

---

# 13. Entitlement vs Permission

This distinction is fundamental.

## Permission

Answers:

> Is the user authorised to perform this action?

Example:

```text id="sub024"
LABORATORY:START
```

## Entitlement

Answers:

> Does the customer's commercial access include this capability?

Example:

```text id="sub025"
VIRTUAL_LAB
```

Access may require both.

---

# 14. Example

A learner may have:

```text id="sub026"
LABORATORY:START permission
```

but their future commercial plan may not include:

```text id="sub027"
VIRTUAL_LAB
```

Result:

```text id="sub028"
Access Denied
Reason:
Commercial entitlement unavailable
```

---

# 15. Opposite Example

An organisation may pay for:

```text id="sub029"
VIRTUAL_LAB
```

but a user may not have:

```text id="sub030"
LABORATORY:PUBLISH
```

Therefore they cannot publish experiments.

Payment never overrides security permission.

---

# 16. Subscription

A Subscription represents an active commercial agreement.

Conceptually:

```text id="sub031"
Customer Account
      ↓
Subscription
      ↓
Plan
      ↓
Entitlements
```

Potential lifecycle:

```text id="sub032"
PENDING
ACTIVE
PAST_DUE
SUSPENDED
CANCELLED
EXPIRED
```

The actual lifecycle will depend on future billing requirements.

---

# 17. Future Technical Boundary

A likely future service is:

```text id="sub033"
subscription-service
```

Possible responsibilities:

```text id="sub034"
Subscription Service
│
├── Customer Account
├── Plan
├── Subscription
├── Entitlement
├── Usage Limit
├── Commercial Override
└── Billing Integration
```

This service should only be implemented when commercial requirements become concrete enough to justify it.

---

# 18. Initial Implementation Rule

During the first educational implementation:

```text id="sub035"
subscription-service
```

does not need to exist.

Core educational capabilities may simply be enabled for development, testing and pilot users.

For example:

```text id="sub036"
AI_ENABLED = true
LABORATORY_ENABLED = false
```

through deployment/feature configuration.

That is acceptable during early development.

---

# 19. Feature Flags During Early Development

Feature flags may be used before the entitlement system exists.

Examples:

```text id="sub037"
ENABLE_AI_TUTOR
ENABLE_ADVANCED_PROGRESS
ENABLE_VIRTUAL_LAB
```

Feature flags answer:

> Is this capability currently enabled in the product/deployment?

They do not answer:

> Has this customer purchased it?

---

# 20. Feature Flag vs Entitlement

Future:

```text id="sub038"
Feature Flag
     ↓
Is feature operationally available?

Entitlement
     ↓
May this customer use it?
```

Example:

```text id="sub039"
Virtual Laboratory feature enabled
+
Customer entitled
+
User authorised
=
Access
```

---

# 21. Future Access Decision

Once commercial access is implemented:

```text id="sub040"
Authentication
      ↓
Permission
      ↓
Relationship / Context
      ↓
Feature Availability
      ↓
Entitlement
      ↓
Resource Policy
      ↓
Access
```

---

# 22. Commercial Access Must Be Backend-Enforced

Future entitlement must not rely only on:

```text id="sub041"
Hidden button
```

or:

```text id="sub042"
Frontend plan name
```

Backend services must enforce entitlement where required.

---

# 23. Local Entitlement Projection

Because backend services use Kafka rather than synchronous REST integration, future services may maintain local entitlement projections.

Example:

```text id="sub043"
Subscription Service
      ↓
EntitlementGranted
      ↓
Kafka
      ↓
Laboratory Service
      ↓
entitlement_projection
```

---

# 24. Why Local Entitlement Projection

Without projection:

```text id="sub044"
Every AI request
      ↓
Call Subscription Service

Every lab action
      ↓
Call Subscription Service
```

This would create:

- synchronous coupling;
- bottlenecks;
- availability dependencies.

The event-driven architecture avoids that.

---

# 25. Future Subscription Events

Potential events:

```text id="sub045"
CustomerAccountCreated
PlanPublished
SubscriptionActivated
SubscriptionRenewed
SubscriptionSuspended
SubscriptionCancelled
SubscriptionExpired
EntitlementGranted
EntitlementRevoked
EntitlementChanged
```

---

# 26. Entitlement Event Example

```json id="sub046"
{
  "eventType": "EntitlementGranted",
  "eventVersion": 1,
  "payload": {
    "customerAccountId": "CA123",
    "entitlementCode": "VIRTUAL_LAB",
    "effectiveFrom": "...",
    "effectiveTo": null
  }
}
```

---

# 27. Future Data Model

Potential `subscription_schema` entities:

```text id="sub047"
CustomerAccount
Plan
PlanCapability
Subscription
SubscriptionEntitlement
EntitlementOverride
UsageLimit
SubscriptionHistory
BillingReference
```

These are architectural candidates, not immediate implementation requirements.

---

# 28. Customer Account Entity

Potential fields:

```text id="sub048"
customer_account_id
customer_type
customer_reference_id
status
created_at
```

The reference may point logically to:

- learner;
- user;
- guardian;
- organisation.

---

# 29. Plan Entity

Potential fields:

```text id="sub049"
plan_id
name
description
status
billing_model
created_at
```

Again, actual plan design is deferred.

---

# 30. Plan Capability

Conceptually:

```text id="sub050"
plan_capability_id
plan_id
capability_code
limit_type
limit_value
```

Example:

```text id="sub051"
AI_TUTOR
limit = 100 interactions/month
```

This is an example, not a committed policy.

---

# 31. Subscription Entity

Potential fields:

```text id="sub052"
subscription_id
customer_account_id
plan_id
status
starts_at
ends_at
renewal_status
created_at
updated_at
```

---

# 32. Entitlement Entity

Potential fields:

```text id="sub053"
entitlement_id
subscription_id
capability_code
status
effective_from
effective_to
configuration
```

---

# 33. Commercial Override

Administrators may eventually need temporary overrides.

Example:

```text id="sub054"
Pilot School
      ↓
VIRTUAL_LAB access
      ↓
90-day pilot
```

Potential record:

```text id="sub055"
EntitlementOverride
```

This should be auditable.

---

# 34. Trial Access

Future trials may use:

```text id="sub056"
Trial
      ↓
Temporary Entitlement
```

rather than hardcoding trial checks across services.

---

# 35. Pilot Programmes

Before full commercialisation, the platform may use pilot access.

Examples:

```text id="sub057"
Pilot school
Pilot coaching centre
Selected learners
Research cohort
```

These may use feature flags or simple manually granted access before full billing infrastructure exists.

---

# 36. Organisation Subscription

A future organisation subscription may grant capabilities to members.

Example:

```text id="sub058"
School
  ↓
Subscription
  ↓
AI_TUTOR
ASSESSMENT
ANALYTICS
```

Eligible members then receive derived access according to organisation policy.

---

# 37. Individual Subscription

A learner may subscribe independently.

Example:

```text id="sub059"
Learner
  ↓
Individual Subscription
  ↓
AI_TUTOR
ADVANCED_PROGRESS
```

The learner does not need a school subscription.

---

# 38. Tutor Subscription

A private tutor may eventually subscribe for features such as:

```text id="sub060"
Learner Management
Advanced Feedback
Tutor Analytics
AI Assistance
```

The exact product packaging is deferred.

---

# 39. Parent-Paid Access

A parent/guardian may pay for a learner.

Conceptually:

```text id="sub061"
Guardian Customer Account
        ↓
Subscription
        ↓
Beneficiary Learner
```

This requires customer and beneficiary to remain separate concepts.

---

# 40. Beneficiary Model

Future subscriptions may have:

```text id="sub062"
Customer
```

and:

```text id="sub063"
Beneficiary
```

Example:

```text id="sub064"
Customer = Parent
Beneficiary = Learner
```

---

# 41. Organisation Seats

Institutional plans may eventually use seat allocation.

Conceptually:

```text id="sub065"
Organisation Subscription
        ↓
100 Learner Seats
        ↓
Allocated Members
```

This should only be implemented if real customer requirements justify it.

---

# 42. Usage Limits

Some future capabilities may have usage limits.

Examples:

- AI interactions;
- storage;
- number of learners;
- analytics reports;
- laboratory sessions.

Usage metering should be introduced only where commercial packaging actually needs it.

---

# 43. Avoid Premature Metering

Do not implement complex metering during the first phase merely because it might be useful someday.

It adds:

- event volume;
- billing complexity;
- reconciliation requirements;
- user-support burden.

---

# 44. Future Usage Metering

If later required:

```text id="sub066"
Capability Used
      ↓
Usage Event
      ↓
Metering
      ↓
Usage Balance
```

This can remain separate from educational evidence.

---

# 45. Usage Is Not Learning Evidence

Commercial usage such as:

```text id="sub067"
10 AI requests
```

does not mean:

```text id="sub068"
learner improved
```

Commercial usage and educational evidence must remain separate.

---

# 46. Billing

Billing is deliberately outside the initial architecture implementation.

Future billing may involve:

- invoices;
- payment provider;
- mobile money;
- cards;
- bank payments;
- organisation invoicing.

The exact payment mechanisms should be selected based on validated markets.

---

# 47. Uganda Commercial Context

The platform may eventually need payment mechanisms suitable for the markets in which it operates.

However, payment-provider selection should occur during commercial implementation, not while solving the core education architecture.

---

# 48. Payment Provider Boundary

Future:

```text id="sub069"
Subscription Service
      ↓
Payment Adapter
      ↓
External Payment Provider
```

Educational services must not integrate directly with payment providers.

---

# 49. Payment Event Boundary

Example:

```text id="sub070"
Payment Confirmed
      ↓
Subscription Service
      ↓
SubscriptionActivated
      ↓
EntitlementGranted
```

Learning Service does not care how payment occurred.

---

# 50. Payment Failure

Payment failure may eventually cause:

```text id="sub071"
Subscription
ACTIVE
   ↓
PAST_DUE
   ↓
SUSPENDED
```

according to commercial policy.

Educational data should not be deleted because payment stops.

---

# 51. Critical Learner Data Principle

This is fundamental:

```text id="sub072"
Subscription expires
      ≠
Delete learner history
```

Learning history, assessment records and other legitimate educational records remain governed by their owning domains and retention policies.

---

# 52. Feature Access After Expiry

Future product policy may decide whether expired users receive:

- read-only access;
- basic access;
- historical access;
- complete feature restriction.

This should be a product decision, not hardcoded architectural behaviour.

---

# 53. Subscription Must Not Own Educational Data

Subscription Service must not own:

- books;
- progress;
- assessments;
- experiments;
- learning activities;
- learner profiles.

It only controls commercial access.

---

# 54. Entitlement Must Not Rewrite Domain Records

Example:

```text id="sub073"
VIRTUAL_LAB entitlement revoked
```

means:

> New laboratory access may be restricted.

It does not mean:

> Delete old experiment attempts.

---

# 55. Free Capabilities

Some future features may remain free.

Potentially:

```text id="sub074"
Basic Library
Curriculum Discovery
Limited Practice
```

but this is not decided in this document.

---

# 56. Paid Capabilities

Some advanced features may eventually become paid.

Potential examples:

```text id="sub075"
Advanced AI
Advanced Analytics
Premium Content
Virtual Laboratory
Advanced Reporting
```

These are possibilities, not commitments.

---

# 57. Virtual Laboratory Commercial Timing

The Virtual Laboratory may be built before entitlement infrastructure.

During development/pilot:

```text id="sub076"
Virtual Laboratory
      ↓
Enabled for authorised test users
```

without:

```text id="sub077"
Payment
Plan
Subscription
Billing
```

This is acceptable.

---

# 58. Why Laboratory May Come First

The Laboratory addresses an educational problem:

> limited access to practical experimentation.

Its educational effectiveness should be validated before deciding:

- whether it is paid;
- how it is packaged;
- whether schools buy it separately;
- whether individuals can subscribe directly.

---

# 59. Commercial Validation After Laboratory

Once Laboratory usage is understood, questions can be answered with evidence:

```text id="sub078"
Do learners use it regularly?
Do teachers assign experiments?
Do schools value it?
Do tutors use it?
What does it cost to operate?
Which experiments create the most value?
```

Only then should packaging be finalised.

---

# 60. Analytics Commercialisation

Likewise, advanced analytics should only become a commercial package once the platform understands what analytics educators actually value.

---

# 61. AI Commercialisation

AI may have real operational cost.

Eventually the platform may need:

- limits;
- premium access;
- organisation quotas.

But during initial development, AI should be evaluated primarily for educational usefulness.

---

# 62. Commercial Packaging Principle

Do not package features based only on technical service boundaries.

Bad:

```text id="sub079"
Library Service Plan
Learning Service Plan
Progress Service Plan
```

Better:

```text id="sub080"
Learner-facing value bundles
```

Commercial packaging should describe outcomes, not architecture.

---

# 63. Capability Dependencies

Some capabilities may depend on others.

Example:

```text id="sub081"
ADVANCED_PROGRESS
     ↓
requires
LEARNING
```

or:

```text id="sub082"
VIRTUAL_LAB
     ↓
may require
LEARNER_PROFILE
```

The entitlement design may model such dependencies later.

---

# 64. Entitlement Hierarchy

Potential future model:

```text id="sub083"
Plan
  ↓
Capabilities
  ↓
Feature Configuration
```

Example:

```text id="sub084"
AI_TUTOR
├── enabled
├── monthly_limit
└── advanced_modes
```

---

# 65. Entitlement Configuration

Some entitlements may contain configuration rather than just yes/no access.

Examples:

```text id="sub085"
AI_TUTOR
  interactions_per_month = 200

LABORATORY
  max_active_sessions = 5
```

Only implement configuration actually required by commercial products.

---

# 66. Entitlement Resolution

A user may receive overlapping entitlements.

Example:

```text id="sub086"
Personal Subscription
       +
School Subscription
```

Future resolution may need to determine effective access.

Possible rule:

> Use the most permissive valid entitlement relevant to the current capability/context.

The exact algorithm should be formally specified later.

---

# 67. Context-Specific Entitlement

An organisation entitlement may apply only within organisation context.

Example:

```text id="sub087"
School A
  ↓
VIRTUAL_LAB
```

may allow Laboratory during School A activity.

A learner's unrelated personal access may depend on separate policy.

---

# 68. Personal Entitlement

A learner's individual entitlement may remain valid outside any organisation.

This supports learner continuity.

---

# 69. Access Resolution Example

Future request:

```text id="sub088"
Learner starts experiment
```

Resolution:

```text id="sub089"
Authenticated?
   ↓
LABORATORY:START permission?
   ↓
Feature enabled?
   ↓
Personal entitlement?
   OR
Organisation-context entitlement?
   ↓
Experiment accessible?
   ↓
Allow
```

---

# 70. Entitlement Caching

Local services may cache entitlement projections.

Care must be taken when access is revoked.

Revocation events should be processed promptly.

---

# 71. Entitlement Expiry

Projection records should include:

```text id="sub090"
effective_from
effective_to
```

so a consumer can deny expired access even if no new event arrives exactly at expiration time.

---

# 72. Security Boundary

Commercial entitlement does not replace the Security Architecture.

Always preserve:

```text id="sub091"
Authenticated
+
Authorised
+
Entitled
```

---

# 73. Commercial Administration

Future authorised administrators may manage:

- plans;
- subscriptions;
- overrides;
- customer accounts.

These operations require dedicated permissions.

Potential permissions:

```text id="sub092"
SUBSCRIPTION:VIEW
SUBSCRIPTION:MANAGE
PLAN:VIEW
PLAN:MANAGE
ENTITLEMENT:GRANT
ENTITLEMENT:REVOKE
```

---

# 74. Audit Requirements

Commercial changes should be audited.

Examples:

```text id="sub093"
Subscription activated
Plan changed
Entitlement manually granted
Entitlement revoked
Commercial override created
```

---

# 75. Commercial Privacy

Subscription records may contain personal/commercial information.

Access should be limited.

A teacher does not need access to a learner's payment details merely because they teach the learner.

---

# 76. Organisation Billing Privacy

Organisation administrators may access organisation billing information where authorised.

Ordinary teachers should not automatically receive that access.

---

# 77. Frontend Commercial Experience

Future UI may include:

```text id="sub094"
Current Access
Enabled Features
Plan
Renewal Status
Upgrade
Manage Subscription
```

but only once commercial functionality exists.

---

# 78. First Implementation UI

During initial development, avoid building elaborate subscription pages.

A simple development capability configuration is enough.

---

# 79. Commercial UX Principle

The learning experience should not become dominated by upgrade prompts.

Education remains the core product.

Commercial messaging should remain contextual and respectful.

---

# 80. No Dark Patterns

Future commercial interfaces should avoid manipulative patterns such as:

- misleading countdowns;
- hidden cancellation;
- confusing downgrade flows;
- disguised charges.

Users should clearly understand what they are buying.

---

# 81. Trial UX

Future trials should clearly communicate:

- trial capability;
- expiration;
- what happens after expiration;
- whether payment will occur automatically.

---

# 82. Organisation Procurement

Schools may eventually use sales/invoicing rather than self-service online subscriptions.

The architecture should therefore not assume all customers use credit-card self-service checkout.

---

# 83. Flexible Billing Architecture

Future commercial design should support different billing arrangements without affecting educational services.

Examples:

```text id="sub095"
Individual self-service
Organisation invoice
Sponsored access
Government programme
NGO-funded programme
Pilot grant
```

---

# 84. Sponsored Access

A future sponsor could fund access for learners.

Conceptually:

```text id="sub096"
Sponsor
  ↓
Commercial Agreement
  ↓
Entitlements
  ↓
Beneficiary Learners
```

This should not require changing learner identity.

---

# 85. Education Programme Access

An education programme may grant temporary access.

Example:

```text id="sub097"
Holiday Programme
     ↓
3 months access
     ↓
Selected learners
```

After programme end, personal learner history should remain according to data policy.

---

# 86. Commercial Access and Organisations

Organisations are educational contexts.

They are not necessarily the only paying entities.

This remains fundamental.

---

# 87. Direct-to-Learner Access

The platform should remain capable of:

```text id="sub098"
Learner
   ↓
Direct Platform Access
```

without requiring school purchase.

---

# 88. Commercial Architecture Does Not Change Learner Identity

This must remain true:

```text id="sub099"
Subscription starts
      ↓
same learner

Subscription ends
      ↓
same learner
```

The commercial lifecycle does not create or destroy learner identity.

---

# 89. Commercial Architecture Does Not Change Progress Authority

```text id="sub100"
Paid user
```

does not receive a different definition of mastery than:

```text id="sub101"
Free user
```

Educational interpretation should remain academically consistent.

---

# 90. Commercial Architecture Does Not Change Assessment Truth

Payment must never influence:

- grade;
- assessment score;
- evidence interpretation.

Commercial access controls availability, not educational truth.

---

# 91. Commercial Architecture Does Not Change Scientific Truth

Paid Laboratory access must not change:

- reaction behaviour;
- simulation laws;
- measurements;
- scientific outcomes.

Scientific truth remains independent of plan.

---

# 92. Deployment Sequence

Recommended sequence:

```text id="sub102"
Core Platform
      ↓
Learning Workflows
      ↓
Assessment
      ↓
Learner Progress
      ↓
AI
      ↓
Coaching / Organisation Maturity
      ↓
Virtual Laboratory
      ↓
Validate Product Value
      ↓
Commercial Access Infrastructure
```

This is directional rather than a rigid release schedule.

---

# 93. Conditions Before Implementation

Subscription/entitlement implementation should preferably begin when there is clearer evidence of:

1. validated learner usage;
2. stable core educational capabilities;
3. real customer demand;
4. identified paying customer types;
5. clear commercial packages;
6. operational-cost understanding;
7. pricing research;
8. payment-method requirements;
9. institutional procurement requirements.

---

# 94. Conditions That Do Not Justify Early Implementation

Do not build the full subscription platform merely because:

- SaaS products usually have subscriptions;
- the architecture contains premium capabilities;
- payment will eventually be needed;
- a competitor charges subscriptions.

Implementation should follow validated requirements.

---

# 95. Future Implementation Phases

When commercial work begins, it may proceed incrementally.

## Commercial Phase 1

```text id="sub103"
Capability definitions
Manual entitlements
Customer accounts
```

## Commercial Phase 2

```text id="sub104"
Plans
Subscriptions
Organisation access
```

## Commercial Phase 3

```text id="sub105"
Payment provider
Billing
Renewal
Invoices
```

## Commercial Phase 4

```text id="sub106"
Usage metering
Advanced pricing
Promotions
Commercial analytics
```

Only implement phases actually needed.

---

# 96. Manual Entitlements First

A useful initial commercial implementation may simply support administrative entitlement grants.

Example:

```text id="sub107"
Pilot Organisation
     ↓
Admin grants
     ↓
VIRTUAL_LAB
```

without full payment automation.

This allows commercial validation with less complexity.

---

# 97. Avoid Building a Billing Platform

The project is an education platform.

It should generally integrate with existing payment providers rather than reinvent:

- payment processing;
- card processing;
- banking infrastructure.

---

# 98. Commercial Service Boundary

Future:

```text id="sub108"
subscription-service
```

should own:

```text id="sub109"
Customer Account
Plan
Subscription
Entitlement
Commercial Lifecycle
```

It should not own:

```text id="sub110"
Learning
Assessment
Progress
Laboratory
AI Content
```

---

# 99. Target Future Commercial Architecture

```text id="sub111"
                       CUSTOMER
                          │
                          ▼
                  Customer Account
                          │
                          ▼
                     Subscription
                          │
                          ▼
                        Plan
                          │
                          ▼
                    Entitlements
                          │
          ┌───────────────┼────────────────┐
          ▼               ▼                ▼
       Library            AI           Laboratory
          │               │                │
          └───────────────┼────────────────┘
                          ▼
                    Capability Access
```

Security remains separate:

```text id="sub112"
User
 ↓
Permission
 ↓
Relationship
 ↓
Context
 ↓
Entitlement
 ↓
Access
```

---

# 100. Architectural Invariants

The following must remain true:

1. Commercial infrastructure is not required for the first educational implementation.
2. Core educational problems are solved before monetisation becomes a development priority.
3. Virtual Laboratory may be developed before full subscription infrastructure.
4. Learner identity does not depend on subscription.
5. Organisation membership does not depend on subscription architecture.
6. Entitlement and permission are different.
7. Subscription does not own educational data.
8. Payment status does not determine educational truth.
9. Expired subscription does not automatically delete learning history.
10. Feature flags and entitlements are different.
11. Plans should package user value, not backend microservices.
12. Individual learners can eventually subscribe directly.
13. Organisations can eventually subscribe independently.
14. Tutors/coaches may become customers without pretending to be schools.
15. Parent/guardian may pay while learner remains beneficiary.
16. Commercial access should use event-driven integration when implemented.
17. Local entitlement projections avoid synchronous service coupling.
18. Pricing is deliberately not defined in this architecture.
19. Payment-provider selection is deferred.
20. Commercial design should follow validated product usage.

---

# 101. Explicit Non-Goals for Initial Development

The initial platform implementation does **not** require:

```text id="sub113"
subscription-service
billing engine
payment gateway
pricing engine
invoice system
seat management
usage metering
coupon system
promotion engine
trial automation
upgrade/downgrade workflow
```

unless product validation changes priorities.

---

# 102. What Should Be Preserved Now

Even though commercial implementation is deferred, current development should preserve:

```text id="sub114"
Clean feature boundaries
Stable capability names
Security permissions
Organisation identity
Learner identity
Event-driven architecture
Extensible API boundaries
```

so commercial access can later be added without redesigning the platform.

---

# 103. Current Implementation Recommendation

For current development:

```text id="sub115"
Commercial Access
      ↓
DEFERRED
```

Use:

```text id="sub116"
development configuration
feature flags
pilot access
manual administrator access
```

where needed.

Focus engineering effort on:

```text id="sub117"
Learner
Curriculum
Library
Learning
Practice
Assessment
Progress
AI
Coaching / Organisation workflows
Virtual Laboratory
```

according to the implementation roadmap.

---

# 104. Decision Checkpoint

Before implementing this architecture, the project should revisit this document and answer:

```text id="sub118"
Who is paying?
What are they paying for?
Why are they willing to pay?
Which capabilities are free?
Which capabilities are paid?
How are organisations charged?
Can individuals subscribe directly?
How should tutors be charged?
How expensive is AI?
How expensive is Laboratory operation?
Which payment channels are required?
```

Only then should the final commercial data model and APIs be frozen.

---

# 105. Final Commercial Principle

The platform should not begin with:

> **How do we charge for every feature?**

It should begin with:

> **How do we solve meaningful learning problems well enough that learners, educators and organisations want continued access?**

Commercial architecture comes after value creation.

The intended evolution is:

```text id="sub119"
Educational Problem
       ↓
Useful Product
       ↓
Real Learner Value
       ↓
Real Educator Value
       ↓
Validated Usage
       ↓
Validated Customer
       ↓
Commercial Packaging
       ↓
Subscription / Entitlement
```

The final rule is:

> **Build the learning platform first. Prove that it solves the problem. Complete and validate major educational capabilities—including the Virtual Laboratory where appropriate. Then introduce commercial access around proven value without allowing billing or subscription concerns to distort the educational architecture.**