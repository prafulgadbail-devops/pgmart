#!/bin/bash
set -euo pipefail

helm repo add stakater https://stakater.github.io/stakater-charts
helm repo update

helm upgrade --install reloader stakater/reloader \
  --version 2.2.20 \
  --namespace kube-system \
  --set reloader.watchGlobally=true \
  --wait --timeout 10m
