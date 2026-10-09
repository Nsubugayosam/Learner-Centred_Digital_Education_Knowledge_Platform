#!/bin/sh
# SR-DATA-001: run as the infrastructure administrator, never an application principal.
set -eu
: "${PGDATABASE:?PGDATABASE must be set}"
: "${PGUSER:?PGUSER must be set}"
: "${PGPASSWORD:?PGPASSWORD must be set}"
: "${AUTH_DB_PASSWORD:?AUTH_DB_PASSWORD must be set}"
: "${LEARNER_DB_PASSWORD:?LEARNER_DB_PASSWORD must be set}"
: "${CURRICULUM_DB_PASSWORD:?CURRICULUM_DB_PASSWORD must be set}"
: "${LIBRARY_DB_PASSWORD:?LIBRARY_DB_PASSWORD must be set}"
: "${LEARNING_DB_PASSWORD:?LEARNING_DB_PASSWORD must be set}"

script_directory=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
psql -X --quiet --set=ON_ERROR_STOP=1 --file="$script_directory/provision-service-users.sql"
printf '%s\n' 'Service database principals and schema permissions provisioned.'
