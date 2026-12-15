-- The signed-in user behind each change. The app sets "app.user" for the length of each transaction
-- (see ChangeHistoryUser). NULL for changes made directly in the database, and for rows from before this column.
ALTER TABLE change_history
    ADD COLUMN app_user TEXT DEFAULT NULLIF(current_setting('app.user', true), '');
