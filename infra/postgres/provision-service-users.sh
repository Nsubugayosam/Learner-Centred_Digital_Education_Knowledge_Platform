#!/bin/sh
# SR-DATA-001: run as the infrastructure administrator, never an application principal.
set -eu
: "${PGDATABASE:?PGDATABASE must be set}"
: "${PGUSER:?PGUSER must be set}"
: "${PGPASSWORD:?PGPASSWORD must be set}"
: "${AUTH_DB_PASSWORD:?AUTH_DB_PASSWORD must be set}"
: "${LEARNER_DB_PASSWORD:?LEARNER_DB_PASSWORD must be set}"
: "${KNOWLEDGE_DB_PASSWORD:?KNOWLEDGE_DB_PASSWORD must be set}"
: "${LEARNING_DB_PASSWORD:?LEARNING_DB_PASSWORD must be set}"
: "${LEARNER_PROGRESS_DB_PASSWORD:?LEARNER_PROGRESS_DB_PASSWORD must be set}"
: "${AI_DB_PASSWORD:?AI_DB_PASSWORD must be set}"
: "${ORGANISATION_DB_PASSWORD:?ORGANISATION_DB_PASSWORD must be set}"
: "${NOTIFICATION_DB_PASSWORD:?NOTIFICATION_DB_PASSWORD must be set}"
: "${AUDIT_DB_PASSWORD:?AUDIT_DB_PASSWORD must be set}"
: "${ANALYTICS_DB_PASSWORD:?ANALYTICS_DB_PASSWORD must be set}"
: "${LABORATORY_DB_PASSWORD:?LABORATORY_DB_PASSWORD must be set}"

script_directory=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
psql -X --quiet --set=ON_ERROR_STOP=1 --file="$script_directory/provision-service-users.sql"
printf '%s\n' 'Service database principals and schema permissions provisioned.'
