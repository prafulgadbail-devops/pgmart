#!/bin/bash
set -euo pipefail
source "$(dirname "$0")/../common.sh"

install metrics-server metrics-server \
  https://kubernetes-sigs.github.io/metrics-server/ 3.14.0 kube-system
