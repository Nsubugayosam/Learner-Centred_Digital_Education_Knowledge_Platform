# DEPLOYMENT & INFRASTRUCTURE ARCHITECTURE

## Learner-Centred Digital Education and Knowledge Platform

**Document:** Deployment & Infrastructure Architecture  
**Version:** 1.0  
**Status:** Architecture Baseline  
**Primary Application Stack:** Next.js, Java Spring Boot, Python AI Service  
**Primary Messaging:** Apache Kafka  
**Primary Database:** PostgreSQL  
**Service Discovery:** Eureka  
**Primary Deployment Goal:** Reliable, secure, independently deployable platform components  
**Future Integrated Domain:** Virtual Laboratory

> Deployment alignment (CHG-019, owner-approved 2026-10-16): Curriculum and Library are
> separate modules of `knowledge-service`; Assessment is a module of `learning-service`.
> Domain authority and requirement IDs are unchanged. See [ADR 0002](../adr/0002-consolidate-knowledge-and-assessment.md).

---

# 1. Purpose

This document defines how the Learner-Centred Digital Education and Knowledge Platform should be deployed and operated across development, testing, staging and production environments.

It establishes:

- deployment topology;
- service runtime model;
- containerisation;
- environment separation;
- API Gateway deployment;
- Eureka deployment;
- Spring Boot services;
- Python AI Service;
- Kafka infrastructure;
- PostgreSQL infrastructure;
- object storage;
- frontend hosting;
- configuration management;
- secrets management;
- networking;
- TLS;
- scaling;
- resilience;
- health checks;
- backups;
- disaster recovery;
- CI/CD;
- deployment sequencing;
- rollback;
- future Virtual Laboratory infrastructure.

The central principle is:

> **Infrastructure should preserve the service and data boundaries already defined by the application architecture while remaining simple enough to operate during the platform's early stages.**

---

# 2. Infrastructure Design Goals

The infrastructure should support:

1. independent deployment;
2. secure communication;
3. environment isolation;
4. predictable configuration;
5. horizontal scaling where justified;
6. recoverability;
7. observability;
8. cost-conscious early deployment;
9. future infrastructure growth without redesigning domain architecture;
10. low operational complexity during initial implementation.

---

# 3. Do Not Overbuild Infrastructure Early

The platform architecture supports future scale.

That does not mean the first deployment requires:

```text id="infra001"
Large Kubernetes Cluster
Multi-region Kafka
Database per service
Global CDN mesh
Complex service mesh
Multi-cloud deployment
```

before real usage exists.

The infrastructure should evolve with demonstrated operational requirements.

---

# 4. Initial Infrastructure Principle

A practical initial production deployment may use:

```text id="infra002"
Containerised Applications
        ↓
Managed / Small Cluster Runtime
        ↓
Single PostgreSQL Instance
        ↓
Kafka
        ↓
Object Storage
```

while maintaining logical boundaries that permit future expansion.

---

# 5. Application Components

Infrastructure must support:

```text id="infra003"
Next.js Frontend

API Gateway

Discovery Service

Authentication Service

Learner Service

Organisation Service

Curriculum module in Knowledge Service

Library module in Knowledge Service

Learning Service

Assessment module in Learning Service

Learner Progress Service

AI Service

Notification Service

Analytics Service

Audit Service

Future Subscription Service

Future Laboratory Service
```

Not all target services must be deployed in the first release.

---

# 6. Environment Model

At minimum:

```text id="infra004"
Development
Testing
Staging
Production
```

Each environment should have:

- separate configuration;
- separate credentials;
- separate databases or database isolation;
- separate Kafka topics/clusters or appropriate logical isolation;
- separate object-storage namespaces.

---

# 7. Development Environment

Purpose:

- local coding;
- unit testing;
- feature development;
- integration experiments.

Developers should be able to run most infrastructure locally.

Possible local architecture:

```text id="infra005"
Docker Compose
├── PostgreSQL
├── Kafka
├── Eureka
├── API Gateway
├── Spring Boot services
└── Python AI Service
```

The Next.js application may run directly through the local development server.

---

# 8. Local Infrastructure Goal

A developer should not need a full production cluster merely to work on:

```text id="infra006"
Library
Learning
Assessment
```

Local infrastructure should remain reasonably lightweight.

---

# 9. Development Dependencies

Where a developer only needs one vertical slice, they may run:

```text id="infra007"
API Gateway
Authentication
Learner
Curriculum
Library
Learning
PostgreSQL
Kafka
```

rather than every target service.

---

# 10. Testing Environment

Testing should support:

- integration tests;
- API tests;
- Kafka tests;
- schema migrations;
- contract tests;
- end-to-end testing.

It should use isolated data.

---

# 11. Staging Environment

Staging should resemble production architecture closely enough to validate:

- deployment;
- environment configuration;
- Kafka;
- database migrations;
- authentication;
- object storage;
- monitoring;
- frontend/backend integration.

---

# 12. Production Environment

Production should prioritise:

- security;
- availability;
- observability;
- backup;
- controlled deployment;
- secrets management;
- capacity management.

---

# 13. Containerisation

All backend services should be containerised.

Conceptually:

```text id="infra008"
Service Source
    ↓
Build
    ↓
Container Image
    ↓
Container Registry
    ↓
Deployment Runtime
```

---

# 14. Container Image Principle

Each deployable service should have its own image.

Example:

```text id="infra009"
authentication-service:1.0.0
learner-service:1.0.0
knowledge-service:1.2.0
ai-service:0.8.0
```

---

# 15. Image Immutability

Published application images should be immutable.

Do not overwrite:

```text id="infra010"
1.0.0
```

with a different build.

Create:

```text id="infra011"
1.0.1
```

or another new version.

---

# 16. Container Registry

A secure registry should store deployable images.

Registry access should be restricted to:

- CI/CD;
- authorised operators;
- deployment runtime.

---

# 17. Multi-Stage Builds

Container builds should use multi-stage techniques where useful to reduce image size.

Example Spring Boot:

```text id="infra012"
Build JAR
   ↓
Copy runtime artifact
   ↓
Minimal Java runtime image
```

---

# 18. Java Runtime

Spring Boot services require a supported Java runtime.

The exact Java version should be standardised across services where practical.

---

# 19. Python Runtime

The AI Service should use:

- pinned dependencies;
- reproducible builds;
- isolated runtime;
- compatible ML/AI libraries.

Avoid unpinned production dependency installations.

---

# 20. Frontend Build

Next.js should be built through CI/CD.

Deployment may support:

```text id="infra013"
Server-rendered Next.js runtime
```

or an appropriate managed Next.js hosting environment.

The choice should preserve controlled access to the API Gateway.

---

# 21. Frontend Hosting

The frontend may be hosted through:

- container runtime;
- managed Next.js platform;
- cloud web-service runtime.

The architecture does not require one provider.

---

# 22. CDN

Static frontend assets may be distributed through a CDN.

Potential CDN content:

```text id="infra014"
JavaScript
CSS
Images
Public static assets
```

Protected educational resources should follow separate access rules.

---

# 23. Backend Runtime

The backend may initially run on:

- Docker-based VM deployment;
- managed container platform;
- lightweight Kubernetes;
- full Kubernetes.

The choice depends on team expertise, scale and operational budget.

---

# 24. Kubernetes Consideration

Kubernetes may become valuable when:

- many services are deployed;
- horizontal scaling is required;
- automated rollout is important;
- high availability becomes necessary;
- operational team capacity exists.

It should not be introduced merely because the platform uses microservices.

---

# 25. Simple Early Deployment

An early pilot may reasonably run:

```text id="infra015"
Reverse Proxy / Gateway
      ↓
Docker Containers
      ↓
PostgreSQL
Kafka
Object Storage
```

on a small number of servers.

The architectural boundaries remain unchanged.

---

# 26. Target Production Topology

Conceptually:

```text id="infra016"
                         INTERNET
                            │
                            ▼
                    TLS / Edge Layer
                            │
                            ▼
                       Next.js
                            │
                            ▼
                      API Gateway
                            │
             ┌──────────────┼──────────────┐
             ▼              ▼              ▼
        Core Services   Supporting      AI Service
                          Services
             │              │              │
             └──────────────┼──────────────┘
                            │
                            ▼
                           Kafka
                            │
             ┌──────────────┼──────────────┐
             ▼              ▼              ▼
        PostgreSQL      Object Storage   Monitoring
```

---

# 27. Network Segmentation

Production architecture should distinguish:

```text id="infra017"
Public Network
Private Application Network
Data Network
```

where infrastructure supports it.

---

# 28. Publicly Exposed Components

Typically only:

```text id="infra018"
Frontend
API Gateway
```

should be directly reachable by users.

---

# 29. Private Services

Business services should normally remain private.

Examples:

```text id="infra019"
learner-service
learning-service
learning-service / assessment module
learner-progress-service
ai-service
```

They are reached through the Gateway or internal infrastructure.

---

# 30. PostgreSQL Network Access

PostgreSQL should not be publicly exposed.

Only authorised service/network identities should connect.

---

# 31. Kafka Network Access

Kafka should remain internal infrastructure.

The browser never connects directly to Kafka.

---

# 32. Eureka Deployment

Eureka should be deployed inside the trusted application network.

Services register:

```text id="infra020"
service name
instance address
health
```

---

# 33. Eureka High Availability

For early stages, one discovery instance may be sufficient in non-critical environments.

Production availability requirements may justify multiple Eureka instances.

This should be based on actual reliability requirements.

---

# 34. API Gateway Deployment

The Gateway should be deployable with more than one instance as traffic grows.

Conceptually:

```text id="infra021"
Load Balancer
    ↓
Gateway 1
Gateway 2
```

Gateway instances should remain stateless where possible.

---

# 35. Load Balancing

Load balancing may occur at:

- edge;
- container runtime;
- Kubernetes service;
- reverse proxy.

The exact mechanism depends on deployment platform.

---

# 36. Stateless Services

Business services should generally remain stateless between requests.

Persistent state belongs in:

- PostgreSQL;
- object storage;
- Kafka;
- appropriate cache/state infrastructure.

---

# 37. Horizontal Scaling

A stateless service can scale:

```text id="infra022"
learning-service x1
      ↓ traffic grows
learning-service x3
```

without changing the data model.

---

# 38. Scaling Should Be Service-Specific

Possible examples:

```text id="infra023"
Library
→ high read volume

AI
→ high compute

Assessment
→ examination spikes

Laboratory
→ simulation compute
```

Each should scale independently when needed.

---

# 39. PostgreSQL Architecture

Initial architecture:

```text id="infra024"
One PostgreSQL physical database
```

with schemas:

```text id="infra025"
identity_schema
learner_schema
organisation_schema
knowledge_schema
learning_schema
learner_progress_schema
notification_schema
analytics_schema
audit_schema
```

Future:

```text id="infra026"
subscription_schema
laboratory_schema
```

---

# 40. Why One Database Initially

Benefits:

- simpler operations;
- lower cost;
- simpler backup;
- simpler provisioning;
- less infrastructure overhead.

Logical service isolation is preserved through schemas and credentials.

---

# 41. Future Database Separation

Because cross-schema application SQL is prohibited, services may later migrate:

```text id="infra027"
learning_schema
```

into:

```text id="infra028"
learning_db
```

without redefining domain ownership.

---

# 42. Database High Availability

Production PostgreSQL may eventually use:

- primary/standby;
- managed HA;
- automated failover.

The level of HA should match actual availability requirements.

---

# 43. Database Connection Pooling

Each service should use controlled connection pooling.

Avoid allowing every service instance to open unbounded database connections.

---

# 44. Database Pool Scaling

When service replicas increase:

```text id="infra029"
service replicas
   ×
connection pool size
```

must remain within database capacity.

---

# 45. Database Migrations

Each service owns migrations for its schema.

Example:

```text id="infra030"
learning-service
   ↓
learning_schema migration
```

---

# 46. Migration Execution

Migrations may run through:

- deployment job;
- application startup with safeguards;
- dedicated migration step.

A standard approach should be selected.

---

# 47. Migration Safety

Production migrations should avoid:

- long table locks;
- destructive changes without backup;
- breaking old service versions during rolling deployment.

---

# 48. Expand-and-Contract Migration

For significant schema changes:

```text id="infra031"
Add new structure
      ↓
Deploy compatible application
      ↓
Migrate data
      ↓
Remove old structure later
```

This supports safer deployments.

---

# 49. Kafka Deployment

Kafka may be:

- self-hosted;
- managed;
- containerised for development.

Production should use an appropriately resilient configuration.

---

# 50. Kafka Broker Availability

Production may require multiple brokers for fault tolerance.

The exact cluster size depends on:

- event volume;
- availability;
- deployment environment.

---

# 51. Kafka Topic Provisioning

Topics should be defined intentionally.

Example:

```text id="infra032"
education.identity.events
education.learner.events
education.organisation.events
education.curriculum.events
education.library.events
education.learning.events
education.assessment.events
education.progress.events
```

Future:

```text id="infra033"
education.subscription.events
education.laboratory.events
```

---

# 52. Kafka Partitions

Partition counts should reflect:

- expected throughput;
- consumer parallelism;
- ordering requirements.

Do not create excessive partitions without need.

---

# 53. Kafka Retention

Retention should support:

- operational recovery;
- projection rebuild;
- replay requirements;
- storage cost;
- privacy.

Exact durations belong to runtime configuration.

---

# 54. Kafka Authentication

Services should use individual Kafka identities.

Example:

```text id="infra034"
learning-service / assessment module
```

should authenticate independently from:

```text id="infra035"
learning-service
```

---

# 55. Kafka ACLs

Permissions should restrict:

- which topics a service can publish;
- which topics it can consume;
- consumer groups.

---

# 56. Object Storage

Object storage should hold large files such as:

```text id="infra036"
Books
PDFs
Images
Audio
Video
```

Future:

```text id="infra037"
Experiment assets
Simulation assets
3D models
Scientific datasets
```

---

# 57. Object Storage Metadata

PostgreSQL stores:

```text id="infra038"
storage_key
file_type
checksum
version
access classification
```

Actual binary content remains in object storage.

---

# 58. Protected Object Access

Protected files should use:

- signed URLs;
- authenticated proxy access;
- time-limited access.

Do not expose permanent public URLs for restricted material.

---

# 59. Object Storage Versioning

Where useful, infrastructure-level object versioning may protect against accidental overwrite.

Application-level resource versioning remains separate.

---

# 60. AI Infrastructure

The AI Service may have different compute needs from Spring Boot services.

Potential requirements:

- more CPU;
- more memory;
- GPU if local models are introduced;
- external-model network access.

---

# 61. External AI Provider Model

Initial architecture may use:

```text id="infra039"
AI Service
    ↓
External Model Provider
```

In this case, AI Service primarily requires:

- network access;
- provider credentials;
- retrieval infrastructure.

---

# 62. Local Model Future

Future:

```text id="infra040"
AI Service
    ↓
Local Model Runtime
    ↓
GPU / Accelerated Infrastructure
```

should remain possible without affecting educational-domain services.

---

# 63. Embedding and Vector Infrastructure

RAG may initially use:

```text id="infra041"
PostgreSQL + vector extension
```

or a dedicated vector/search service.

The choice should reflect actual volume and operational simplicity.

---

# 64. Search Infrastructure

Initial search may use PostgreSQL full-text capabilities.

Dedicated search infrastructure may be added for:

- complex ranking;
- semantic search;
- large-scale indexing.

---

# 65. Cache Infrastructure

A distributed cache such as Redis may be introduced later for:

- frequently accessed projections;
- rate limits;
- short-lived state;
- AI result caching;
- session support where required.

It is not mandatory for every early deployment.

---

# 66. Cache Is Not Source of Truth

Anything stored in cache must be recoverable from authoritative systems.

---

# 67. Configuration Management

Configuration should be externalised from application binaries.

Examples:

```text id="infra042"
DATABASE_URL
KAFKA_BROKERS
EUREKA_URL
OBJECT_STORAGE_ENDPOINT
AI_PROVIDER
```

---

# 68. Environment Variables

Environment variables may be used for non-complex runtime configuration.

Secrets should be handled through a secure secrets mechanism.

---

# 69. Secrets

Secrets include:

```text id="infra043"
database passwords
Kafka credentials
JWT signing keys
AI provider keys
object storage credentials
SMTP credentials
```

---

# 70. Secrets Principle

Secrets must never be:

- hardcoded;
- committed to Git;
- built into public frontend bundles;
- printed in logs.

---

# 71. Secret Rotation

Infrastructure should support rotation without major application redesign.

---

# 72. TLS

Production traffic should use TLS.

At minimum:

```text id="infra044"
Browser ↔ Edge / Frontend
Browser ↔ API Gateway
```

Internal service TLS depends on deployment security model but should be supported.

---

# 73. Certificate Management

Certificates should be automatically renewed where infrastructure permits.

Avoid manual processes that risk production expiry.

---

# 74. DNS

Use stable service/domain names.

Example public names conceptually:

```text id="infra045"
app.example.com
api.example.com
```

Actual domains are outside this architecture document.

---

# 75. Firewall Rules

Network rules should follow least privilege.

Example:

```text id="infra046"
Internet
   ↓
Gateway
```

not:

```text id="infra047"
Internet
   ↓
PostgreSQL
```

---

# 76. Egress Controls

Where feasible, restrict outbound connections.

For example:

```text id="infra048"
AI Service
→ approved AI provider
```

rather than unrestricted internet access.

---

# 77. Backup Architecture

Backups should cover:

```text id="infra049"
PostgreSQL
Object Storage
Critical configuration
```

Kafka backup requirements depend on retention and recovery strategy.

---

# 78. PostgreSQL Backup

Production should support:

- scheduled backups;
- transaction-log/WAL backup where appropriate;
- point-in-time recovery where justified.

---

# 79. Backup Testing

A backup is not trustworthy until restore is tested.

Periodic recovery tests should be performed.

---

# 80. Object Storage Backup

Important content assets should use:

- replication;
- object versioning;
- backup;

depending on provider capability and importance.

---

# 81. Kafka Recovery

Kafka recovery should consider:

- broker replication;
- retained event logs;
- topic configuration;
- consumer offsets.

---

# 82. Recovery Objectives

Production should eventually define:

```text id="infra050"
RPO
Recovery Point Objective

RTO
Recovery Time Objective
```

Exact targets should be based on business requirements.

---

# 83. Disaster Recovery

Future mature infrastructure may include:

```text id="infra051"
Primary Region
      ↓ failure
Recovery Environment
```

Multi-region operation is not required initially unless business need demands it.

---

# 84. Data Residency

If future regulatory/customer requirements impose data residency constraints, infrastructure may need region-specific deployment.

The architecture should not assume all data must always be global.

---

# 85. CI/CD Pipeline

Conceptually:

```text id="infra052"
Code Commit
   ↓
Build
   ↓
Unit Tests
   ↓
Static Analysis
   ↓
Dependency Scan
   ↓
Container Build
   ↓
Container Scan
   ↓
Push Image
   ↓
Deploy
   ↓
Health Check
   ↓
Integration / Smoke Test
```

---

# 86. Source Control

Each service should be version-controlled.

Whether the platform uses:

- monorepo;
- multi-repository;

is a project-management decision.

The deployment architecture supports either.

---

# 87. Monorepo Consideration

A monorepo may simplify:

- shared CI;
- coordinated changes;
- documentation;
- common libraries.

But independent deployability must remain.

---

# 88. Deployment Artifact Version

Every deployed application should have an identifiable version.

Example:

```text id="infra053"
knowledge-service 1.4.2
```

This should appear in operational metadata.

---

# 89. Build Provenance

Where practical, deployments should record:

```text id="infra054"
git commit
build number
image digest
deployment time
```

This improves incident diagnosis.

---

# 90. Automated Tests Before Deployment

Production deployment should require successful:

- unit tests;
- integration tests;
- contract tests;
- security scans;
- selected end-to-end tests.

---

# 91. Database Migration Gate

CI/CD should detect migrations and ensure appropriate deployment ordering.

---

# 92. Deployment Strategies

Potential strategies:

```text id="infra055"
Rolling Deployment
Blue/Green
Canary
```

The platform may start with rolling deployment.

---

# 93. Rolling Deployment

Example:

```text id="infra056"
Service v1 x3
      ↓
Replace one instance at a time
      ↓
Service v2 x3
```

APIs/events/schema changes must remain temporarily compatible.

---

# 94. Blue/Green Deployment

May later be useful for:

- high-risk releases;
- rapid rollback.

Not mandatory initially.

---

# 95. Canary Deployment

Future mature operation may release:

```text id="infra057"
5% traffic
      ↓
monitor
      ↓
50%
      ↓
100%
```

for high-risk features.

---

# 96. Rollback

Every deployment should have a rollback strategy.

Rollback must account for:

- application version;
- database migrations;
- event contract compatibility.

---

# 97. Database Rollback Warning

Database migrations may be difficult to reverse.

Prefer forward-compatible fixes rather than destructive rollback when data has already changed.

---

# 98. Event Compatibility During Deployment

A newer producer may coexist temporarily with older consumers.

Therefore event evolution must support deployment overlap.

---

# 99. API Compatibility During Deployment

Likewise, frontend and backend versions may overlap.

Avoid deployments requiring every component to change simultaneously.

---

# 100. Service Startup

A service startup sequence may include:

```text id="infra058"
Load Configuration
     ↓
Connect Database
     ↓
Apply / verify migrations
     ↓
Connect Kafka
     ↓
Register Eureka
     ↓
Become Ready
```

Exact sequence may differ.

---

# 101. Graceful Shutdown

Services should:

- stop accepting new traffic;
- finish active requests where practical;
- stop Kafka consumption safely;
- commit offsets appropriately;
- close resources.

---

# 102. Health Probes

Container runtime should use:

```text id="infra059"
Liveness
Readiness
Startup
```

probes where supported.

---

# 103. Auto-Restart

Failed service processes may be restarted automatically.

Restart loops should trigger alerts.

---

# 104. Autoscaling

Autoscaling may use signals such as:

```text id="infra060"
CPU
Memory
Request Rate
Kafka Lag
Custom Workload
```

It should be introduced when metrics justify it.

---

# 105. AI Autoscaling

AI may need scaling based on:

```text id="infra061"
request concurrency
model latency
queue depth
CPU/GPU
```

---

# 106. Assessment Scaling

During examination periods, Assessment module in Learning Service may require temporary additional capacity.

---

# 107. Laboratory Scaling

Future Laboratory may require scaling based on:

```text id="infra062"
active simulations
simulation compute
concurrent experiment sessions
```

---

# 108. Simulation Execution

Initial architecture:

```text id="infra063"
laboratory-service
   ↓
simulation module
```

No separate runtime is initially required.

---

# 109. Future Simulation Runtime

If simulation becomes computationally heavy:

```text id="infra064"
laboratory-service
      ↓
simulation-execution-service
      ↓
specialised compute
```

may be introduced.

---

# 110. Simulation Infrastructure Criteria

Extraction may be justified by:

- high CPU requirements;
- high concurrency;
- specialised language/runtime;
- GPU/accelerated compute;
- need for fault isolation.

---

# 111. 2D Laboratory Infrastructure

A 2D-first browser laboratory should generally require modest infrastructure.

Much rendering may occur client-side while trusted state is validated server-side.

---

# 112. 3D Future

3D assets may increase:

- CDN usage;
- object-storage requirements;
- browser GPU demand;
- asset size.

They should be introduced selectively.

---

# 113. Virtual Reality Future

VR/AR infrastructure is explicitly outside early deployment scope.

The platform architecture should not optimise prematurely for VR.

---

# 114. Notification Infrastructure

Notification Service may integrate with:

```text id="infra065"
Email Provider
Push Provider
Future SMS Provider
```

External-provider credentials should be isolated.

---

# 115. Notification Failure Isolation

Provider outage should not bring down domain services.

Kafka-based notification consumption helps isolate this.

---

# 116. Analytics Infrastructure

Initially, Analytics may use:

```text id="infra066"
PostgreSQL analytics_schema
```

Later, high volume may justify:

- warehouse;
- column database;
- lakehouse.

---

# 117. Audit Infrastructure

Initially:

```text id="infra067"
audit_schema
```

may be sufficient.

Large-scale immutable audit workloads may later justify dedicated storage.

---

# 118. Logging Infrastructure

Production should aggregate logs centrally.

Components:

```text id="infra068"
Services
   ↓
Log Collector
   ↓
Central Log Store
   ↓
Search / Dashboard
```

---

# 119. Metrics Infrastructure

Conceptually:

```text id="infra069"
Services
   ↓
Metrics Collection
   ↓
Time-Series Store
   ↓
Dashboards / Alerts
```

---

# 120. Tracing Infrastructure

Conceptually:

```text id="infra070"
Services
   ↓
OpenTelemetry / Trace Export
   ↓
Trace Store
   ↓
Trace Viewer
```

Exact products belong to deployment implementation.

---

# 121. Observability Isolation

Monitoring systems should be protected.

They may contain:

- infrastructure details;
- identifiers;
- operational data.

They should not be publicly accessible.

---

# 122. Infrastructure as Code

Infrastructure should increasingly be defined as code.

Potential approaches:

- Terraform;
- cloud-native templates;
- Kubernetes manifests;
- Helm.

Exact tooling may be selected later.

---

# 123. Why Infrastructure as Code

Benefits:

- repeatability;
- review;
- disaster recovery;
- environment consistency;
- change history.

---

# 124. Environment Drift

Infrastructure-as-code reduces the risk that:

```text id="infra071"
Staging
```

and:

```text id="infra072"
Production
```

have undocumented manual differences.

---

# 125. Production Access

Direct production infrastructure access should be restricted.

Operators should use:

- least privilege;
- MFA where possible;
- audited administrative access.

---

# 126. SSH / Shell Access

Avoid routine manual server modification.

Production changes should normally happen through deployment/configuration systems.

---

# 127. Patch Management

Underlying:

- operating systems;
- container base images;
- database;
- Kafka;
- runtime libraries;

must receive security updates.

---

# 128. Container Security

Container images should be scanned for:

- known vulnerabilities;
- unnecessary packages;
- outdated dependencies.

---

# 129. Non-Root Containers

Where practical, containers should run as non-root users.

---

# 130. Filesystem Security

Application containers should use read-only filesystems where practical, with explicit writable locations.

---

# 131. Resource Limits

Containers should have CPU/memory requests and limits where supported.

This reduces one service's ability to exhaust shared infrastructure.

---

# 132. JVM Memory

Spring Boot services should have appropriate JVM memory configuration aligned with container limits.

---

# 133. Python Memory

AI workloads may have significantly different memory requirements and should be sized separately.

---

# 134. Rate Limiting Infrastructure

Gateway-level rate limits may protect:

- login;
- AI;
- downloads;
- search;
- expensive simulation endpoints.

---

# 135. DDoS Protection

Public infrastructure may eventually use provider-level:

- DDoS protection;
- WAF;
- traffic filtering.

The need depends on exposure and scale.

---

# 136. Web Application Firewall

A WAF may be introduced for public endpoints.

It complements but does not replace application security.

---

# 137. Time Synchronisation

Infrastructure should maintain consistent system time.

This is important for:

- tokens;
- Kafka events;
- audit;
- distributed tracing.

---

# 138. UTC Storage

Backend systems should operate using UTC timestamps.

User timezone conversion occurs at presentation boundaries.

---

# 139. Backup Environment Isolation

Backups should use credentials separate from ordinary application service accounts where practical.

---

# 140. Backup Encryption

Backups should be encrypted where supported.

---

# 141. Backup Retention

Retention should be defined according to:

- recovery need;
- cost;
- privacy;
- regulatory requirements.

---

# 142. Database Restore Test

Regularly test:

```text id="infra073"
Backup
   ↓
Restore into isolated environment
   ↓
Validate application access
```

---

# 143. Recovery Runbook

Production should eventually document:

```text id="infra074"
Database failure
Kafka failure
Object storage failure
Gateway failure
AI provider failure
```

and recovery steps.

---

# 144. Dependency Failure Principle

Not every dependency failure should produce total platform outage.

Example:

```text id="infra075"
AI provider down
```

should degrade:

```text id="infra076"
AI assistance
```

not:

```text id="infra077"
entire learning platform
```

---

# 145. Kafka Failure Behaviour

With outbox:

```text id="infra078"
Kafka unavailable
     ↓
Domain transaction succeeds
     ↓
Event stays in outbox
     ↓
Kafka restored
     ↓
Event published
```

---

# 146. Database Failure Behaviour

If PostgreSQL is unavailable, most authoritative operations will fail.

This is a high-severity infrastructure dependency.

---

# 147. Object Storage Failure

If object storage is unavailable:

- resource files may fail to load;
- metadata APIs may remain available;
- learning features not requiring files may continue.

---

# 148. Discovery Failure

Services should tolerate temporary Eureka disruption after discovery where runtime architecture permits.

Eureka outage should not unnecessarily terminate healthy application instances.

---

# 149. AI Provider Failure

AI Service should return controlled degradation.

It should not continuously retry expensive requests without limits.

---

# 150. External Provider Timeouts

All external calls should use:

- connection timeout;
- request timeout;
- bounded retry.

Avoid indefinite blocking.

---

# 151. Circuit Breakers

Circuit-breaker patterns may be used for external dependencies such as:

- AI providers;
- email providers;
- payment providers later.

The architecture's normal business-service integration through Kafka reduces the need for many synchronous circuit breakers between domains.

---

# 152. Notification Retry

Notification providers may use retry queues.

A failed email must not roll back:

```text id="infra079"
AssessmentMarked
```

---

# 153. Production Data Access

Developers should not routinely query production databases manually.

Operational tooling and support APIs should be preferred.

---

# 154. Database Administrative Access

Administrative database credentials should be separate from application credentials and tightly controlled.

---

# 155. Scaling Phases

Infrastructure may evolve through stages.

## Phase A — Development / Early Pilot

```text id="infra080"
Small container environment
Single PostgreSQL
Small Kafka deployment
Object storage
Basic monitoring
```

## Phase B — Growing Usage

```text id="infra081"
Container orchestration
Multiple service replicas
PostgreSQL HA
Kafka HA
Central observability
CDN
```

## Phase C — Large Deployment

```text id="infra082"
Advanced autoscaling
Separate physical databases where justified
Dedicated analytics storage
Specialised AI compute
Specialised simulation execution
Regional infrastructure where required
```

---

# 156. Infrastructure Must Follow Usage

Do not move to Phase C because:

> "The architecture may eventually need it."

Move because:

- actual load;
- availability;
- cost;
- customer requirements;

justify it.

---

# 157. First Useful Deployment Slice

An early platform deployment may contain:

```text id="infra083"
Next.js
API Gateway
Eureka
Authentication Service
Learner Service
Organisation Service
Curriculum module in Knowledge Service
Library module in Knowledge Service
Learning Service
PostgreSQL
Kafka
Object Storage
```

This supports the first educational vertical slice.

---

# 158. Second Deployment Expansion

Add:

```text id="infra084"
Assessment module in Learning Service
Learner Progress Service
AI Service
Notification Service
Audit Service
```

as the product develops.

---

# 159. Later Deployment Expansion

Add when justified:

```text id="infra085"
Analytics Service
Subscription Service
Laboratory Service
```

Subscription remains deferred according to the commercial architecture.

---

# 160. Virtual Laboratory Deployment

Future:

```text id="infra086"
Next.js Laboratory UI
       ↓
API Gateway
       ↓
Laboratory Service
       ↓
Scientific Model / Simulation
       ↓
PostgreSQL laboratory_schema
       ↓
Object Storage
       ↓
Kafka
```

---

# 161. Laboratory Static Assets

Potential assets:

```text id="infra087"
2D graphics
3D models
sound
reference images
experiment data
```

should be distributed through appropriate object storage/CDN mechanisms.

---

# 162. Laboratory Historical Reproducibility

Infrastructure should preserve references to:

```text id="infra088"
experiment version
scientific model version
asset version
```

needed to explain historical attempts.

---

# 163. Simulation Determinism

If controlled randomness is used, relevant seeds/configuration may need persistence.

This is a domain concern supported by infrastructure storage.

---

# 164. Deployment Security Invariant

Production infrastructure should ensure:

```text id="infra089"
Internet
   ↓
Controlled Edge
   ↓
Frontend / Gateway
   ↓
Private Services
   ↓
Private Data Infrastructure
```

---

# 165. No Public Database

PostgreSQL must not be exposed as a public application interface.

---

# 166. No Public Kafka

Kafka must not be exposed to browsers or arbitrary external clients.

---

# 167. No Service Secrets in Frontend

Next.js browser bundles must never contain backend secrets.

---

# 168. Environment-Specific Secrets

Development credentials must not be reused in production.

---

# 169. Deployment Documentation

Every service should document:

```text id="infra090"
Runtime requirements
Ports
Environment variables
Database schema
Kafka topics
Health endpoints
Resource requirements
```

---

# 170. Operational Ownership

Each deployed service should have an identified owner.

Example:

| Service | Operational Responsibility |
|---|---|
| Authentication | Identity/security owner |
| Learner | Core platform team |
| Library | Content/library team |
| AI | AI team |
| Laboratory | Laboratory team |

During early development the same people may own several services.

---

# 171. Infrastructure Cost Awareness

Infrastructure decisions should consider:

- database cost;
- Kafka cost;
- AI usage;
- object storage;
- bandwidth;
- monitoring;
- simulation compute.

Operational cost should be measured before major commercial packaging decisions.

---

# 172. Low-Bandwidth Delivery

Infrastructure should support learners on constrained networks through:

- CDN caching;
- compressed static assets;
- optimised media;
- HTTP caching;
- resumable transfers where useful.

---

# 173. Static Resource Caching

Public/static assets may use long cache durations with versioned filenames.

Protected educational content requires access-aware caching.

---

# 174. API Caching

Only cache APIs where domain semantics make it safe.

Good candidates:

- published curriculum metadata;
- public catalogue metadata.

Poor candidates:

- private learner progress;
- active assessment state.

---

# 175. Cache Invalidation

Caching must respect authoritative updates.

Avoid serving archived/revoked content indefinitely.

---

# 176. Deployment Logging

Every deployment should create a record containing:

```text id="infra091"
service
version
environment
deployed_at
deployment_id
```

This supports correlation with incidents.

---

# 177. Release Notes

Production releases should document significant:

- features;
- database changes;
- API changes;
- event changes;
- infrastructure changes.

---

# 178. Deployment Approval

High-risk production deployments may require approval.

This can evolve as team size and operational maturity increase.

---

# 179. Emergency Deployment

The platform should have a controlled emergency path for critical fixes.

Emergency should not mean bypassing all audit and versioning.

---

# 180. Roll Forward Preference

Where possible:

```text id="infra092"
Bad release
   ↓
Fix
   ↓
new release
```

may be safer than attempting destructive database rollback.

---

# 181. Maintenance Windows

Significant infrastructure work may use scheduled maintenance where zero-downtime changes are impractical.

Learners and organisations should receive appropriate communication.

---

# 182. Zero-Downtime Goal

Routine application releases should aim for zero or minimal learner-visible downtime.

---

# 183. Infrastructure Testing

Tests should include:

- deployment tests;
- health checks;
- migration tests;
- failover tests;
- backup restore tests;
- Kafka recovery tests;
- secret/config validation.

---

# 184. Failure Injection

As operational maturity grows, controlled failure tests may verify:

```text id="infra093"
What happens if Kafka fails?
What happens if AI provider fails?
What happens if one service instance dies?
```

---

# 185. Load Testing

Load test critical workflows:

- login;
- catalogue search;
- reader access;
- practice submission;
- assessment submission;
- AI requests.

Future:

- simulation sessions.

---

# 186. Assessment Load Tests

Examination-style bursts may differ from ordinary traffic.

Test concurrent:

```text id="infra094"
assessment starts
autosaves
submissions
```

---

# 187. AI Load Tests

Measure:

```text id="infra095"
request concurrency
provider limits
token throughput
latency
cost
```

---

# 188. Laboratory Load Tests

Future:

```text id="infra096"
concurrent experiments
simulation CPU
asset bandwidth
measurement writes
```

---

# 189. Infrastructure Architecture Summary

```text id="infra097"
                          USERS
                            │
                            ▼
                     Internet / TLS
                            │
              ┌─────────────┴─────────────┐
              ▼                           ▼
          Next.js                    API Gateway
                                          │
                          ┌───────────────┼──────────────┐
                          ▼               ▼              ▼
                       Spring          Python         Future
                       Services        AI Service     Laboratory
                          │               │              │
                          └───────────────┼──────────────┘
                                          │
                  ┌───────────────────────┼──────────────────────┐
                  ▼                       ▼                      ▼
             PostgreSQL                 Kafka              Object Storage
                  │                       │
                  └───────────────┬───────┘
                                  ▼
                          Observability Stack
```

---

# 190. Architectural Invariants

The following must remain true:

1. Frontend and Gateway are the primary public application entry points.
2. Business services remain privately deployed.
3. PostgreSQL is not publicly exposed.
4. Kafka is internal infrastructure.
5. Services have independent container images.
6. Application configuration is externalised.
7. Secrets are not committed to source control.
8. Each service uses its own database identity where practical.
9. Each service uses scoped Kafka permissions.
10. One PostgreSQL database may be used initially.
11. Logical schema ownership remains intact.
12. Object storage holds large binary assets.
13. Core services remain deployable without AI.
14. AI may scale independently.
15. AI-provider failure must not disable core learning.
16. Subscription infrastructure is deferred until commercially justified.
17. Laboratory infrastructure is introduced when the Laboratory is implemented.
18. Simulation execution remains inside Laboratory initially.
19. Infrastructure complexity grows only when actual usage justifies it.
20. Backup and restore are treated as operational capabilities, not assumptions.

---

# 191. Final Deployment Principle

The platform should not begin by asking:

> **What is the most sophisticated infrastructure we could build?**

It should ask:

> **What is the simplest infrastructure that safely and reliably supports the architecture and current product stage?**

The intended evolution is:

```text id="infra098"
Simple
   ↓
Observable
   ↓
Reliable
   ↓
Repeatable
   ↓
Scalable
   ↓
Highly Available
```

rather than:

```text id="infra099"
Complex
   ↓
Expensive
   ↓
Difficult to operate
   ↓
Underused
```

The final rule is:

> **Containerise deployable components, expose only the frontend and controlled API edge, keep data infrastructure private, externalise configuration and secrets, preserve schema and event ownership, automate builds and deployments, measure before scaling, test recovery, and allow infrastructure sophistication to grow with actual learner and customer usage rather than ahead of it.**