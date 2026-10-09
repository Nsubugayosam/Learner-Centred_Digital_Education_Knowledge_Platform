-- Infrastructure provisioning, not a service migration. Only the five active domains are managed.
-- Preserve tables, data, indexes, sequences, and Flyway history; never REASSIGN OWNED globally.
\set ON_ERROR_STOP on
\set ECHO none
\set VERBOSITY terse
\getenv auth_password AUTH_DB_PASSWORD
\getenv learner_password LEARNER_DB_PASSWORD
\getenv curriculum_password CURRICULUM_DB_PASSWORD
\getenv library_password LIBRARY_DB_PASSWORD
\getenv learning_password LEARNING_DB_PASSWORD

BEGIN;
-- Do not log SQL containing the injected passwords, even on an administrative SQL error.
SET LOCAL log_statement = 'none';
SET LOCAL log_min_error_statement = 'panic';
SET LOCAL password_encryption = 'scram-sha-256';
SELECT pg_advisory_xact_lock(hashtext('education.platform.service-schema-permissions'));

DO $provision$
DECLARE
    service RECORD;
    object RECORD;
    managed_roles TEXT[] := ARRAY['authentication_service_db_user', 'learner_service_db_user',
                                  'curriculum_service_db_user', 'library_service_db_user',
                                  'learning_service_db_user'];
    managed_schemas TEXT[] := ARRAY['identity_schema', 'learner_schema',
                                    'curriculum_schema', 'library_schema', 'learning_schema'];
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
        ('curriculum_service_db_user', 'curriculum_schema'),
        ('library_service_db_user', 'library_schema'),
        ('learning_service_db_user', 'learning_schema')) AS mapping(role_name, schema_name)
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
           OR EXISTS (SELECT 1 FROM pg_proc p JOIN pg_namespace n ON n.oid = p.pronamespace
                   WHERE n.nspname = service.schema_name)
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
        ('curriculum_service_db_user', 'curriculum_schema'),
        ('library_service_db_user', 'library_schema'),
        ('learning_service_db_user', 'learning_schema')) AS mapping(role_name, schema_name)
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
    END LOOP;
END;
$provision$;

-- psql reads credentials from its environment; escaped SQL literals prevent password injection.
-- ECHO none and quiet mode prevent these generated statements from being printed.
SELECT format('ALTER ROLE authentication_service_db_user PASSWORD %L', :'auth_password') \gexec
SELECT format('ALTER ROLE learner_service_db_user PASSWORD %L', :'learner_password') \gexec
SELECT format('ALTER ROLE curriculum_service_db_user PASSWORD %L', :'curriculum_password') \gexec
SELECT format('ALTER ROLE library_service_db_user PASSWORD %L', :'library_password') \gexec
SELECT format('ALTER ROLE learning_service_db_user PASSWORD %L', :'learning_password') \gexec
COMMIT;
