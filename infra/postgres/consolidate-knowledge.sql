-- CHG-019 / ADR 0002. Administrator-only metadata move; invoked inside provisioning transaction.
-- Never drop schemas, copy/delete rows, repair Flyway, or reset a volume.
DO $consolidate$
DECLARE
    source_schema TEXT;
    module_name TEXT;
    item RECORD;
    permitted TEXT[];
    existing_count INTEGER;
BEGIN
    PERFORM pg_advisory_xact_lock(hashtext('education.platform.knowledge-consolidation'));
    FOREACH source_schema IN ARRAY ARRAY['curriculum_schema', 'library_schema'] LOOP
        module_name := split_part(source_schema, '_', 1);
        permitted := CASE module_name WHEN 'curriculum' THEN
            ARRAY['subjects','concepts','curriculum_frameworks','education_levels',
                  'learning_outcomes','concept_relationships','flyway_schema_history']
            ELSE ARRAY['resources','resource_curriculum_mappings','learner_projections',
                       'reader_states','bookmarks','books','editions','resource_files',
                       'highlights','resource_annotations','flyway_schema_history'] END;
        SELECT count(*) INTO existing_count FROM pg_class c JOIN pg_namespace n ON n.oid=c.relnamespace
            WHERE n.nspname=source_schema AND c.relkind='r';
        IF existing_count = 0 THEN
            CONTINUE; -- Fresh installation or already-migrated empty legacy schema.
        END IF;
        IF existing_count <> cardinality(permitted)
           OR EXISTS (SELECT 1 FROM pg_class c JOIN pg_namespace n ON n.oid=c.relnamespace
                      WHERE n.nspname=source_schema AND
                       (c.relkind NOT IN ('r','i','S') OR (c.relkind='r' AND c.relname<>ALL(permitted))))
           OR EXISTS (SELECT 1 FROM pg_proc p JOIN pg_namespace n ON n.oid=p.pronamespace
                      WHERE n.nspname=source_schema)
           OR EXISTS (SELECT 1 FROM pg_type t JOIN pg_namespace n ON n.oid=t.typnamespace
                      WHERE n.nspname=source_schema AND t.typtype IN ('d','e')) THEN
            RAISE EXCEPTION 'Unexpected Knowledge source objects require review: %', source_schema;
        END IF;
        IF EXISTS (SELECT 1 FROM pg_class c JOIN pg_namespace n ON n.oid=c.relnamespace
                   WHERE n.nspname='knowledge_schema' AND (c.relname=ANY(permitted)
                     OR c.relname='flyway_'||module_name||'_history')) THEN
            RAISE EXCEPTION 'Mixed Knowledge migration state requires review: %', source_schema;
        END IF;
        IF EXISTS (SELECT 1 FROM pg_namespace WHERE nspname=source_schema
                   AND pg_get_userbyid(nspowner) NOT IN (current_user, module_name||'_service_db_user'))
           OR EXISTS (SELECT 1 FROM pg_class c JOIN pg_namespace n ON n.oid=c.relnamespace
                   WHERE n.nspname=source_schema AND pg_get_userbyid(c.relowner)
                     NOT IN (current_user, module_name||'_service_db_user')) THEN
            RAISE EXCEPTION 'Unexpected source owner requires review: %', source_schema;
        END IF;
        -- Bound lock acquisition. Existing services must be quiesced by the cutover runbook.
        PERFORM set_config('lock_timeout', '10s', true);
        FOR item IN SELECT c.relname FROM pg_class c JOIN pg_namespace n ON n.oid=c.relnamespace
                    WHERE n.nspname=source_schema AND c.relkind='r' ORDER BY c.relname LOOP
            EXECUTE format('LOCK TABLE %I.%I IN ACCESS EXCLUSIVE MODE',source_schema,item.relname);
        END LOOP;
        EXECUTE format('SELECT count(*) FROM %I.flyway_schema_history WHERE NOT success',source_schema)
            INTO existing_count;
        IF existing_count <> 0 THEN
            RAISE EXCEPTION 'Failed source migrations require review';
        END IF;
        -- Histories have identically named indexes; rename before moving either history.
        FOR item IN SELECT c.relname FROM pg_class c JOIN pg_namespace n ON n.oid=c.relnamespace
                    WHERE n.nspname=source_schema AND c.relkind='i'
                      AND c.relname LIKE 'flyway_schema_history%' LOOP
            EXECUTE format('ALTER INDEX %I.%I RENAME TO %I',source_schema,item.relname,
                replace(item.relname,'flyway_schema_history','flyway_'||module_name||'_history'));
        END LOOP;
        EXECUTE format('ALTER TABLE %I.flyway_schema_history RENAME TO %I',source_schema,
                       'flyway_'||module_name||'_history');
        FOR item IN SELECT c.relname FROM pg_class c JOIN pg_namespace n ON n.oid=c.relnamespace
                    WHERE n.nspname=source_schema AND c.relkind='r' ORDER BY c.relname LOOP
            EXECUTE format('ALTER TABLE %I.%I SET SCHEMA knowledge_schema',source_schema,item.relname);
            EXECUTE format('ALTER TABLE knowledge_schema.%I OWNER TO knowledge_service_db_user',item.relname);
        END LOOP;
        -- Preserve the empty schema and old role for rollback, without access to moved data.
        IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname=module_name||'_service_db_user') THEN
            EXECUTE format('REVOKE ALL ON SCHEMA knowledge_schema FROM %I',module_name||'_service_db_user');
            EXECUTE format('REVOKE ALL ON ALL TABLES IN SCHEMA knowledge_schema FROM %I',module_name||'_service_db_user');
            EXECUTE format('REVOKE ALL ON ALL SEQUENCES IN SCHEMA knowledge_schema FROM %I',module_name||'_service_db_user');
        END IF;
    END LOOP;
    -- Retain legacy role names for rollback, but prevent removed deployments from reconnecting.
    FOREACH module_name IN ARRAY ARRAY['curriculum', 'library'] LOOP
        IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname=module_name||'_service_db_user') THEN
            EXECUTE format('ALTER ROLE %I NOLOGIN',module_name||'_service_db_user');
        END IF;
    END LOOP;
END;
$consolidate$;
