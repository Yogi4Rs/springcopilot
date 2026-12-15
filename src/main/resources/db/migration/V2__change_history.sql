-- Version 1 is db/schema.sql. From here on, change the schema with a new file (V3__..., V4__...), never by editing an old one.

-- Every insert, update and delete on the classroom tables, with the row before and after.
-- Written by triggers, so changes made directly in the database (DBeaver, psql) are recorded too.
CREATE TABLE change_history (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    changed_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    table_name  TEXT        NOT NULL,
    action      TEXT        NOT NULL CHECK (action IN ('INSERT', 'UPDATE', 'DELETE')),
    old_row     JSONB,  -- NULL for INSERT
    new_row     JSONB,  -- NULL for DELETE
    changed_by  TEXT        NOT NULL DEFAULT session_user  -- the database user, not a person
);

CREATE INDEX change_history_table_time_idx ON change_history (table_name, changed_at);

CREATE FUNCTION record_change() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    INSERT INTO change_history (table_name, action, old_row, new_row)
    VALUES (TG_TABLE_NAME, TG_OP,
            CASE WHEN TG_OP <> 'INSERT' THEN to_jsonb(OLD) END,
            CASE WHEN TG_OP <> 'DELETE' THEN to_jsonb(NEW) END);
    RETURN NULL;  -- ignored for AFTER triggers
END $$;

-- Updates get their own trigger so that saving a row without changing it is not recorded.
DO $$
DECLARE
    t TEXT;
BEGIN
    FOREACH t IN ARRAY ARRAY['address', 'classroom', 'teacher', 'student', 'subject_teacher'] LOOP
        EXECUTE format('CREATE TRIGGER record_insert_delete AFTER INSERT OR DELETE ON %I '
                       'FOR EACH ROW EXECUTE FUNCTION record_change()', t);
        EXECUTE format('CREATE TRIGGER record_update AFTER UPDATE ON %I '
                       'FOR EACH ROW WHEN (OLD IS DISTINCT FROM NEW) EXECUTE FUNCTION record_change()', t);
    END LOOP;
END $$;
