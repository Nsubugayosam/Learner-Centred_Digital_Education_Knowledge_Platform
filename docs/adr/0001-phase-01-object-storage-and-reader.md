# ADR 0001: Phase 1 object storage and reader

Date: 2026-10-08. Status: Accepted implementation choice within roadmap §§33–37.

Phase 1 requires actual externally stored content and one Next.js learner experience. Use a
single private SeaweedFS S3-compatible object-store container on a retained named volume for
local development. Library owns its bucket, metadata, file versions/checksums and access checks.
Use the AWS Java S3 client; credentials remain server-side. No browser contacts the store.
Library proxies authenticated content after checking publication and access classification.
SeaweedFS's documented `mini` deployment supplies local S3 without a distributed deployment:
https://github.com/seaweedfs/seaweedfs#quick-start. Pin the pulled image digest in Compose.
This is the object-storage capability already required by the architecture, not a new business
service or database ownership change. Production deployment/HA remains outside Phase 1.

The first reader supports UTF-8 plain-text articles/books with stable paragraph/selection
positions, alongside file metadata. This small format supports real reading, highlighting,
annotations, bookmarks and resume accessibly without introducing PDF/EPUB rendering libraries.
Additional media formats remain future extensions; initial resource formats are explicitly
optional in roadmap §34. Store content only in S3, never relational content columns.

The Next.js server forwards an allowlisted API surface to the existing Gateway. HttpOnly,
SameSite session cookies hold Authentication-issued tokens, with same-origin checks on writes.
It does not sign identity tokens or replace Authentication. Login includes the existing OTP
challenge/verification flow. Browser tests exercise the real services and Kafka, not mocked APIs.

A curated development catalogue uses documented stable logical IDs across independently owned
seed records. It neither queries another schema nor calls another domain at service startup.
Existing random-ID fixtures and learner records are preserved. These fixtures are not a general
content-authoring/publication workflow, which the roadmap explicitly avoids overbuilding.
