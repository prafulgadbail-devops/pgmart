#!/bin/bash
set -euo pipefail
source "$(dirname "$0")/../common.sh"

install external-secrets external-secrets \
  https://charts.external-secrets.io 2.15.0 external-secrets \
  --set installCRDs=true \
  --set serviceAccount.create=true \
  --set serviceAccount.name=external-secrets
