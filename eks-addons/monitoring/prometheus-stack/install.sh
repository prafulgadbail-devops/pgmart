#!/bin/bash
set -euo pipefail
source "$(dirname "$0")/../../common.sh"

A='grafana.ingress.annotations.alb\.ingress\.kubernetes\.io'

install kube-prometheus-stack kube-prometheus-stack \
  https://prometheus-community.github.io/helm-charts 96.2.1 monitoring \
  -f "$ADDONS_DIR/monitoring/prometheus-stack/values.yaml" \
  --set-string "$A/certificate-arn=$(cert_arn)" \
  --set-string "$A/security-groups=$ALB_SG" \
  --set-string "grafana.grafana\.ini.server.root_url=https://$DOMAIN/grafana/"
