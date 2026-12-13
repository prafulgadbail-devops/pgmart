#!/bin/bash
set -euo pipefail

echo "[INFO] Creating namespaces..."
kubectl apply -f namespaces/namespaces.yaml

echo "[INFO] Installing EBS CSI Driver..."
bash ebs-csi-driver/install.sh

echo "[INFO] Installing AWS Load Balancer Controller..."
bash aws-load-balancer-controller/install.sh

echo "[INFO] Installing Metrics Server..."
bash metrics-server/install.sh

echo "[INFO] Installing External Secrets Operator..."
bash external-secrets/install.sh

echo "[INFO] Installing Reloader..."
bash reloader/install.sh

echo "[INFO] Installing Cluster Autoscaler..."
bash cluster-autoscaler/install.sh

echo "[INFO] Installing Prometheus Stack..."
bash monitoring/prometheus-stack/install.sh

echo "[INFO] Installing Loki..."
bash monitoring/loki/install.sh

echo "[INFO] Installing Alloy..."
bash monitoring/alloy/install.sh

echo "[INFO] All addons installed successfully."
