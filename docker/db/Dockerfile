# PostgreSQL with the classroom tables and starting data.
# Build from the project root:
#   docker build -f docker/db/Dockerfile -t yogi4rs/springcopilotclassroomdb src/main/resources/db
#
# The scripts run once, in alphabetical order, and only when the data directory is empty.
# Stay on 17: a newer major version can't read an existing data directory without a migration.
FROM postgres:17

COPY schema.sql /docker-entrypoint-initdb.d/01-schema.sql
COPY data.sql /docker-entrypoint-initdb.d/02-data.sql
