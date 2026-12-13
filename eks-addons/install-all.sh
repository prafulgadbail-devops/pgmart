#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")"
source ./common.sh

echo "[CHECK] cluster, ALB security group, logs bucket, certificate"
aws eks update-kubeconfig --region "$AWS_REGION" --name "$CLUSTER_NAME"
kubectl get nodes
SG=$(aws ec2 describe-security-groups --region "$AWS_REGION" \
  --filters Name=group-name,Values="$ALB_SG" --query 'SecurityGroups[0].GroupId' --output text)
[ "$SG" != "None" ] || { echo "[ERROR] security group $ALB_SG not found (run terraform)"; exit 1; }
aws s3api head-bucket --bucket "$LOKI_BUCKET" >/dev/null || { echo "[ERROR] bucket $LOKI_BUCKET not found"; exit 1; }
[ "$(cert_arn)" != "None" ] || { echo "[ERROR] no ACM certificate for $DOMAIN"; exit 1; }

kubectl apply -f namespaces/namespaces.yaml

for addon in ebs-csi-driver aws-load-balancer-controller metrics-server external-secrets \
             reloader cluster-autoscaler monitoring/prometheus-stack monitoring/loki monitoring/alloy; do
  echo "[INFO] Installing $addon..."
  bash "$addon/install.sh"
done

echo "[INFO] All addons installed successfully."
