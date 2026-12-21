-- Disposable-container credentials only; never used by Compose or production.
CREATE ROLE progress_test LOGIN PASSWORD 'test-only-progress-password';
CREATE SCHEMA learner_progress_schema AUTHORIZATION progress_test;
CREATE SCHEMA other_domain;
CREATE TABLE other_domain.private_data (id INTEGER);
REVOKE ALL ON SCHEMA public FROM PUBLIC;
REVOKE CREATE, TEMPORARY ON DATABASE test FROM PUBLIC;
