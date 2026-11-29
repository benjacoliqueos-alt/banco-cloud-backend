#!/usr/bin/env bash
set -euo pipefail
bootstrap=kafka1:29092,kafka2:29092,kafka3:29092
kafka-topics --bootstrap-server "$bootstrap" --create --if-not-exists --topic banco.inscripciones.v1 --partitions 3 --replication-factor 3 --config min.insync.replicas=2 --config retention.ms=604800000 --config cleanup.policy=delete --config segment.ms=3600000
kafka-topics --bootstrap-server "$bootstrap" --create --if-not-exists --topic banco.beneficios.v1 --partitions 3 --replication-factor 3 --config min.insync.replicas=2 --config retention.ms=-1 --config cleanup.policy=compact --config segment.ms=3600000 --config min.cleanable.dirty.ratio=0.1
for topic in banco.inscripciones.v1.dlt banco.beneficios.v1.dlt; do
  kafka-topics --bootstrap-server "$bootstrap" --create --if-not-exists --topic "$topic" --partitions 3 --replication-factor 3 --config min.insync.replicas=2 --config retention.ms=1209600000 --config cleanup.policy=delete
done
kafka-topics --bootstrap-server "$bootstrap" --describe
