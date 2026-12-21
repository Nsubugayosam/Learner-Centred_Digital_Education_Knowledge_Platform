-- Disposable-container credentials only; never used by Compose or production.
CREATE ROLE organisation_test LOGIN PASSWORD 'test-only-organisation-password';
CREATE SCHEMA organisation_schema AUTHORIZATION organisation_test;
CREATE SCHEMA other_domain;
CREATE TABLE other_domain.private_data (id INTEGER);
REVOKE ALL ON SCHEMA public FROM PUBLIC;
REVOKE CREATE, TEMPORARY ON DATABASE test FROM PUBLIC;
