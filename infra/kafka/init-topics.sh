#!/bin/sh
# Education platform Kafka topic provisioning — infrastructure-owned, not application-owned.
#
# Reads the topic list from topics.conf (mounted alongside this script) rather than embedding it
# here, so that file stays the single authoritative manifest — see its own header comment for the
# full contract. Application services never create topics themselves; they only reference these
# same names (auto.create.topics.enable=false — see docker-compose.yml's kafka service).
#
# Deliberately just kafka-topics.sh calls driven by a plain text manifest, no compose- or
# container-specific assumptions beyond the bootstrap address — so this script and topics.conf can
# move to real deployment infrastructure later (Terraform, a Helm post-install job, a CI/CD
# pipeline step, ...) without any application-code change.
set -eu

BOOTSTRAP_SERVER="${KAFKA_BOOTSTRAP_SERVER:-kafka:9092}"
MANIFEST="${KAFKA_TOPICS_MANIFEST:-/kafka-topics/topics.conf}"

echo "Provisioning education platform Kafka topics on ${BOOTSTRAP_SERVER} from ${MANIFEST}..."

grep -v '^\s*#' "$MANIFEST" | grep -v '^\s*$' | while IFS=: read -r topic partitions replication retention; do
  echo "  - ${topic} (partitions=${partitions}, replication-factor=${replication}, retention-ms=${retention:-default})"
  /opt/kafka/bin/kafka-topics.sh --bootstrap-server "$BOOTSTRAP_SERVER" \
    --create --if-not-exists \
    --topic "$topic" \
    --partitions "$partitions" \
    --replication-factor "$replication"
  # --create --if-not-exists leaves an existing topic untouched, so retention is applied with an
  # idempotent alter that also corrects topics created before the setting existed (CHG-068).
  if [ -n "${retention:-}" ]; then
    /opt/kafka/bin/kafka-configs.sh --bootstrap-server "$BOOTSTRAP_SERVER" \
      --alter --entity-type topics --entity-name "$topic" \
      --add-config "retention.ms=${retention},segment.ms=${retention}"
  fi
done

echo "Done. Current topics on ${BOOTSTRAP_SERVER}:"
/opt/kafka/bin/kafka-topics.sh --bootstrap-server "$BOOTSTRAP_SERVER" --list
