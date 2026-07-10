DO $$
DECLARE
    table_rec record;
    column_rec record;
    current_table_name text;
BEGIN
    FOR table_rec IN
        SELECT table_name
        FROM information_schema.tables
        WHERE table_schema = 'public'
          AND table_type = 'BASE TABLE'
          AND table_name NOT IN ('flyway_schema_history')
    LOOP
        current_table_name := upper(table_rec.table_name);
        EXECUTE format('ALTER TABLE %I RENAME TO %I', table_rec.table_name, current_table_name);

        FOR column_rec IN
            SELECT column_name
            FROM information_schema.columns
            WHERE table_schema = 'public'
              AND table_name = current_table_name
        LOOP
            EXECUTE format('ALTER TABLE %I RENAME COLUMN %I TO %I', current_table_name, column_rec.column_name, upper(column_rec.column_name));
        END LOOP;
    END LOOP;
END $$;
