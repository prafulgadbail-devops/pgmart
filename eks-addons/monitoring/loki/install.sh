#!/bin/bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"

helm repo add grafana https://grafana.github.io/helm-charts
helm repo update

helm upgrade --install loki grafana/loki \
  --version 7.7.0 \
  --namespace monitoring \
  -f "$SCRIPT_DIR/values.yaml" \
  --wait --timeout 10m
