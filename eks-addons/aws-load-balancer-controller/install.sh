#!/bin/bash
set -euo pipefail

helm repo add eks https://aws.github.io/eks-charts
helm repo update

helm upgrade --install aws-load-balancer-controller eks/aws-load-balancer-controller \
  --version 3.7.1 \
  --namespace kube-system \
  --set clusterName=pgmart-cluster \
  --set region=ap-south-1 \
  --set vpcId=vpc-00727674f2526b82f \
  --set serviceAccount.create=true \
  --set serviceAccount.name=aws-load-balancer-controller \
  --wait --timeout 10m
