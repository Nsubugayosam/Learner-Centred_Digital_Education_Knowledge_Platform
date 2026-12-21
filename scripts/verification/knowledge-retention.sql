-- Administrator-only read probe. Output contains counts/hashes, never private row values.
\set ON_ERROR_STOP on
CREATE TEMP TABLE retained_knowledge (logical_table TEXT, row_count BIGINT, digest TEXT);
DO $probe$
DECLARE item RECORD; logical_name TEXT;
BEGIN
    FOR item IN SELECT n.nspname, c.relname FROM pg_class c JOIN pg_namespace n ON n.oid=c.relnamespace
        WHERE n.nspname IN ('curriculum_schema','library_schema','knowledge_schema') AND c.relkind='r'
        ORDER BY n.nspname,c.relname LOOP
        logical_name := CASE WHEN item.relname='flyway_schema_history'
            THEN 'flyway_'||split_part(item.nspname,'_',1)||'_history' ELSE item.relname END;
        EXECUTE format('INSERT INTO retained_knowledge SELECT %L,count(*),'
            'md5(coalesce(string_agg(row_to_json(t)::text, %L ORDER BY row_to_json(t)::text),%L)) '
            'FROM %I.%I t',logical_name,'','',item.nspname,item.relname);
    END LOOP;
END;
$probe$;
COPY (SELECT * FROM retained_knowledge ORDER BY logical_table) TO STDOUT WITH CSV HEADER;
