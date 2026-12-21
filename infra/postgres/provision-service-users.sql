-- Infrastructure provisioning, not a service migration. Only the six active services are managed.
-- Preserve tables, data, indexes, sequences, and Flyway/migration history; never REASSIGN OWNED
-- globally.
\set ON_ERROR_STOP on
\set ECHO none
\set VERBOSITY terse
\getenv auth_password AUTH_DB_PASSWORD
\getenv learner_password LEARNER_DB_PASSWORD
\getenv knowledge_password KNOWLEDGE_DB_PASSWORD
\getenv learning_password LEARNING_DB_PASSWORD
\getenv learner_progress_password LEARNER_PROGRESS_DB_PASSWORD
\getenv ai_password AI_DB_PASSWORD
\getenv organisation_password ORGANISATION_DB_PASSWORD
\getenv notification_password NOTIFICATION_DB_PASSWORD
\getenv audit_password AUDIT_DB_PASSWORD
\getenv analytics_password ANALYTICS_DB_PASSWORD
\getenv laboratory_password LABORATORY_DB_PASSWORD

BEGIN;
-- Do not log SQL containing the injected passwords, even on an administrative SQL error.
SET LOCAL log_statement = 'none';
SET LOCAL log_min_error_statement = 'panic';
SET LOCAL password_encryption = 'scram-sha-256';
SELECT pg_advisory_xact_lock(hashtext('education.platform.service-schema-permissions'));

-- ADR 0005: pgvector lives in `public` (the conventional, un-scoped install location), never
-- inside a per-service managed schema -- its own operator/cast functions would otherwise trip
-- the "unexpected service objects" guard below on every subsequent run, since those functions
-- are not something ai-service's own migrations created. `public` is already exempt from the
-- top-level unexpected-schema check and is not audited by the per-service object-ownership
-- loop, so this requires no change to either. ai_service_db_user is granted bare USAGE on
-- `public` below so its own migrations can reference `public.vector(...)` by qualified name —
-- never granted anything on public's (nonexistent) tables.
CREATE EXTENSION IF NOT EXISTS vector;

DO $provision$
DECLARE
    service RECORD;
    object RECORD;
    managed_roles TEXT[] := ARRAY['authentication_service_db_user', 'learner_service_db_user',
                                  'knowledge_service_db_user',
                                  'learning_service_db_user', 'learner_progress_service_db_user',
                                  'ai_service_db_user', 'organisation_service_db_user',
                                  'notification_service_db_user', 'audit_service_db_user',
                                  'analytics_service_db_user', 'laboratory_service_db_user'];
    managed_schemas TEXT[] := ARRAY['identity_schema', 'learner_schema',
                                    'knowledge_schema', 'learning_schema', 'curriculum_schema', 'library_schema',
                                    'learner_progress_schema', 'ai_schema', 'organisation_schema',
                                    'notification_schema', 'audit_schema', 'analytics_schema',
                                    'laboratory_schema'];
    other_role TEXT;
BEGIN
    IF current_database() <> 'education_platform_db' THEN
        RAISE EXCEPTION 'Provisioning is restricted to education_platform_db';
    END IF;
    IF EXISTS (SELECT 1 FROM pg_namespace WHERE nspname NOT LIKE 'pg_%'
               AND nspname <> 'information_schema' AND nspname <> 'public'
               AND nspname <> ALL(managed_schemas)) THEN
        RAISE EXCEPTION 'Unexpected application schema requires an ownership review';
    END IF;

    -- Refuse unexpected authority or ownership rather than silently overriding it.
    FOR service IN SELECT * FROM (VALUES
        ('authentication_service_db_user', 'identity_schema'),
        ('learner_service_db_user', 'learner_schema'),
        ('knowledge_service_db_user', 'knowledge_schema'),
        ('learning_service_db_user', 'learning_schema'),
        ('learner_progress_service_db_user', 'learner_progress_schema'),
        ('ai_service_db_user', 'ai_schema'),
        ('organisation_service_db_user', 'organisation_schema'),
        ('notification_service_db_user', 'notification_schema'),
        ('audit_service_db_user', 'audit_schema'),
        ('analytics_service_db_user', 'analytics_schema'),
        ('laboratory_service_db_user', 'laboratory_schema')) AS mapping(role_name, schema_name)
    LOOP
        IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = service.role_name
                   AND (rolsuper OR rolcreatedb OR rolcreaterole OR rolreplication
                        OR rolbypassrls OR rolinherit OR NOT rolcanlogin))
           OR EXISTS (SELECT 1 FROM pg_auth_members m JOIN pg_roles r
                      ON r.oid = m.member OR r.oid = m.roleid WHERE r.rolname = service.role_name) THEN
            RAISE EXCEPTION 'Existing service role authority requires review: %', service.role_name;
        END IF;
        IF EXISTS (SELECT 1 FROM pg_namespace WHERE nspname = service.schema_name
                   AND pg_get_userbyid(nspowner) NOT IN (current_user, service.role_name))
           OR EXISTS (SELECT 1 FROM pg_class c JOIN pg_namespace n ON n.oid = c.relnamespace
                      WHERE n.nspname = service.schema_name
                      AND pg_get_userbyid(c.relowner) NOT IN (current_user, service.role_name)) THEN
            RAISE EXCEPTION 'Existing service schema/object ownership requires review: %', service.schema_name;
        END IF;
        IF EXISTS (SELECT 1 FROM pg_class c JOIN pg_namespace n ON n.oid = c.relnamespace
                   WHERE n.nspname = service.schema_name AND c.relkind NOT IN ('r', 'p', 'i', 'I', 'S'))
           -- The one reviewed exception (CHG-055): audit's append-only trigger function.
           OR EXISTS (SELECT 1 FROM pg_proc p JOIN pg_namespace n ON n.oid = p.pronamespace
                   WHERE n.nspname = service.schema_name
                   AND NOT (n.nspname = 'audit_schema'
                            AND p.proname = 'audit_events_are_append_only'))
           OR EXISTS (SELECT 1 FROM pg_type t JOIN pg_namespace n ON n.oid = t.typnamespace
                      WHERE n.nspname = service.schema_name AND t.typtype IN ('d', 'e')) THEN
            RAISE EXCEPTION 'Unexpected service objects require an ownership review';
        END IF;
    END LOOP;

    EXECUTE format('REVOKE ALL ON DATABASE %I FROM PUBLIC', current_database());
    EXECUTE 'REVOKE ALL ON SCHEMA public FROM PUBLIC';
    FOREACH other_role IN ARRAY managed_roles LOOP
        IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = other_role) THEN
            EXECUTE format('CREATE ROLE %I LOGIN NOINHERIT NOSUPERUSER NOCREATEDB NOCREATEROLE '
                           'NOREPLICATION NOBYPASSRLS', other_role);
        END IF;
        EXECUTE format('REVOKE ALL ON DATABASE %I FROM %I', current_database(), other_role);
        EXECUTE format('GRANT CONNECT ON DATABASE %I TO %I', current_database(), other_role);
        EXECUTE format('REVOKE ALL ON SCHEMA public FROM %I', other_role);
    END LOOP;

    FOR service IN SELECT * FROM (VALUES
        ('authentication_service_db_user', 'identity_schema'),
        ('learner_service_db_user', 'learner_schema'),
        ('knowledge_service_db_user', 'knowledge_schema'),
        ('learning_service_db_user', 'learning_schema'),
        ('learner_progress_service_db_user', 'learner_progress_schema'),
        ('ai_service_db_user', 'ai_schema'),
        ('organisation_service_db_user', 'organisation_schema'),
        ('notification_service_db_user', 'notification_schema'),
        ('audit_service_db_user', 'audit_schema'),
        ('analytics_service_db_user', 'analytics_schema'),
        ('laboratory_service_db_user', 'laboratory_schema')) AS mapping(role_name, schema_name)
    LOOP
        EXECUTE format('CREATE SCHEMA IF NOT EXISTS %I AUTHORIZATION %I', service.schema_name, service.role_name);
        EXECUTE format('ALTER SCHEMA %I OWNER TO %I', service.schema_name, service.role_name);

        -- Table ownership also moves its indexes/composite type; owned sequences follow the table.
        FOR object IN SELECT c.relname FROM pg_class c JOIN pg_namespace n ON n.oid = c.relnamespace
                      WHERE n.nspname = service.schema_name AND c.relkind IN ('r', 'p')
        LOOP
            EXECUTE format('ALTER TABLE %I.%I OWNER TO %I', service.schema_name, object.relname, service.role_name);
        END LOOP;
        FOR object IN SELECT c.relname FROM pg_class c JOIN pg_namespace n ON n.oid = c.relnamespace
                      WHERE n.nspname = service.schema_name AND c.relkind = 'S'
        LOOP
            EXECUTE format('ALTER SEQUENCE %I.%I OWNER TO %I', service.schema_name, object.relname, service.role_name);
        END LOOP;

        EXECUTE format('REVOKE ALL ON SCHEMA %I FROM PUBLIC', service.schema_name);
        EXECUTE format('REVOKE ALL ON ALL TABLES IN SCHEMA %I FROM PUBLIC', service.schema_name);
        EXECUTE format('REVOKE ALL ON ALL SEQUENCES IN SCHEMA %I FROM PUBLIC', service.schema_name);
        FOREACH other_role IN ARRAY managed_roles LOOP
            IF other_role <> service.role_name THEN
                EXECUTE format('REVOKE ALL ON SCHEMA %I FROM %I', service.schema_name, other_role);
                EXECUTE format('REVOKE ALL ON ALL TABLES IN SCHEMA %I FROM %I', service.schema_name, other_role);
                EXECUTE format('REVOKE ALL ON ALL SEQUENCES IN SCHEMA %I FROM %I', service.schema_name, other_role);
            END IF;
        END LOOP;
        EXECUTE format('GRANT USAGE, CREATE ON SCHEMA %I TO %I', service.schema_name, service.role_name);
        EXECUTE format('GRANT ALL ON ALL TABLES IN SCHEMA %I TO %I', service.schema_name, service.role_name);
        EXECUTE format('GRANT ALL ON ALL SEQUENCES IN SCHEMA %I TO %I', service.schema_name, service.role_name);
        EXECUTE format('ALTER ROLE %I IN DATABASE %I SET search_path = %I',
                       service.role_name, current_database(), service.schema_name);
        EXECUTE format('ALTER DEFAULT PRIVILEGES FOR ROLE %I REVOKE ALL ON TABLES FROM PUBLIC', service.role_name);
        EXECUTE format('ALTER DEFAULT PRIVILEGES FOR ROLE %I REVOKE ALL ON SEQUENCES FROM PUBLIC', service.role_name);
        EXECUTE format('ALTER DEFAULT PRIVILEGES FOR ROLE %I REVOKE EXECUTE ON FUNCTIONS FROM PUBLIC', service.role_name);
        EXECUTE format('ALTER DEFAULT PRIVILEGES FOR ROLE %I REVOKE USAGE ON TYPES FROM PUBLIC', service.role_name);

        -- ai_service_db_user alone needs bare USAGE on `public` to reference `public.vector(...)`
        -- by qualified name (search_path stays scoped to ai_schema like every other service).
        -- No grant on public's tables/sequences/functions -- USAGE only resolves type lookups.
        IF service.role_name = 'ai_service_db_user' THEN
            EXECUTE format('GRANT USAGE ON SCHEMA public TO %I', service.role_name);
        END IF;
    END LOOP;
END;
$provision$;

\ir consolidate-knowledge.sql

-- psql reads credentials from its environment; escaped SQL literals prevent password injection.
-- ECHO none and quiet mode prevent these generated statements from being printed.
SELECT format('ALTER ROLE authentication_service_db_user PASSWORD %L', :'auth_password') \gexec
SELECT format('ALTER ROLE learner_service_db_user PASSWORD %L', :'learner_password') \gexec
SELECT format('ALTER ROLE knowledge_service_db_user PASSWORD %L', :'knowledge_password') \gexec
SELECT format('ALTER ROLE learning_service_db_user PASSWORD %L', :'learning_password') \gexec
SELECT format('ALTER ROLE learner_progress_service_db_user PASSWORD %L', :'learner_progress_password') \gexec
SELECT format('ALTER ROLE ai_service_db_user PASSWORD %L', :'ai_password') \gexec
SELECT format('ALTER ROLE organisation_service_db_user PASSWORD %L', :'organisation_password') \gexec
SELECT format('ALTER ROLE notification_service_db_user PASSWORD %L', :'notification_password') \gexec
SELECT format('ALTER ROLE audit_service_db_user PASSWORD %L', :'audit_password') \gexec
SELECT format('ALTER ROLE analytics_service_db_user PASSWORD %L', :'analytics_password') \gexec
SELECT format('ALTER ROLE laboratory_service_db_user PASSWORD %L', :'laboratory_password') \gexec
COMMIT;
