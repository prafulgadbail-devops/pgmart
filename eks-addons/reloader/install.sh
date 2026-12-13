#!/bin/bash
set -euo pipefail
source "$(dirname "$0")/../common.sh"

install reloader reloader \
  https://stakater.github.io/stakater-charts 2.2.20 kube-system \
  --set reloader.watchGlobally=true
