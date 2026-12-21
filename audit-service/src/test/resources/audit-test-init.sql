-- Disposable-container credentials only; never used by Compose or production.
CREATE ROLE audit_test LOGIN PASSWORD 'test-only-audit-password';
CREATE SCHEMA audit_schema AUTHORIZATION audit_test;
CREATE SCHEMA other_domain;
CREATE TABLE other_domain.private_data (id INTEGER);
REVOKE ALL ON SCHEMA public FROM PUBLIC;
REVOKE CREATE, TEMPORARY ON DATABASE test FROM PUBLIC;
