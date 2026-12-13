#!/bin/bash
set -euo pipefail
source "$(dirname "$0")/../../common.sh"

install loki loki https://grafana.github.io/helm-charts 7.7.0 monitoring \
  -f "$ADDONS_DIR/monitoring/loki/values.yaml" \
  --set loki.storage.bucketNames.chunks="$LOKI_BUCKET" \
  --set loki.storage.bucketNames.ruler="$LOKI_BUCKET" \
  --set loki.storage.bucketNames.admin="$LOKI_BUCKET" \
  --set loki.storage.s3.region="$AWS_REGION"
