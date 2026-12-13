#!/bin/bash
set -euo pipefail
source "$(dirname "$0")/../../common.sh"

install alloy alloy https://grafana.github.io/helm-charts 1.16.1 monitoring \
  -f "$ADDONS_DIR/monitoring/alloy/values.yaml"
