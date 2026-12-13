#!/bin/bash
set -euo pipefail
source "$(dirname "$0")/../common.sh"

install cluster-autoscaler cluster-autoscaler \
  https://kubernetes.github.io/autoscaler 9.61.0 kube-system \
  --set autoDiscovery.clusterName="$CLUSTER_NAME" \
  --set awsRegion="$AWS_REGION" \
  --set rbac.serviceAccount.create=true \
  --set rbac.serviceAccount.name=cluster-autoscaler \
  --set extraArgs.balance-similar-node-groups=true \
  --set extraArgs.skip-nodes-with-system-pods=false
