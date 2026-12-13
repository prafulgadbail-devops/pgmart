#!/bin/bash
set -euo pipefail
source "$(dirname "$0")/../common.sh"

install aws-ebs-csi-driver aws-ebs-csi-driver \
  https://kubernetes-sigs.github.io/aws-ebs-csi-driver 2.70.0 kube-system \
  --set controller.serviceAccount.create=true \
  --set controller.serviceAccount.name=ebs-csi-controller-sa

# gp3 becomes the default storage class instead of gp2
kubectl patch storageclass gp2 \
  -p '{"metadata":{"annotations":{"storageclass.kubernetes.io/is-default-class":"false"}}}' || true
kubectl apply -f "$ADDONS_DIR/ebs-csi-driver/storageclass.yaml"
