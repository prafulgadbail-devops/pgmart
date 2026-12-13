#!/bin/bash
set -euo pipefail
source "$(dirname "$0")/../common.sh"

# VPC ID comes from the cluster, so a new VPC needs no edit
VPC_ID=$(aws eks describe-cluster --name "$CLUSTER_NAME" --region "$AWS_REGION" \
  --query 'cluster.resourcesVpcConfig.vpcId' --output text)

install aws-load-balancer-controller aws-load-balancer-controller \
  https://aws.github.io/eks-charts 3.7.1 kube-system \
  --set clusterName="$CLUSTER_NAME" \
  --set region="$AWS_REGION" \
  --set vpcId="$VPC_ID" \
  --set serviceAccount.create=true \
  --set serviceAccount.name=aws-load-balancer-controller
