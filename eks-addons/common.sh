ADDONS_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
source "$ADDONS_DIR/config.env"

# install <release> <chart> <repo-url> <version> <namespace> [extra helm args]
# Downloads only this chart's repo, and retries 3 times on network errors
install() {
  local release=$1 chart=$2 repo=$3 version=$4 namespace=$5
  shift 5
  for try in 1 2 3; do
    helm upgrade --install "$release" "$chart" --repo "$repo" --version "$version" \
      --namespace "$namespace" --wait --timeout 10m "$@" && return 0
    echo "[WARN] $release failed (try $try of 3)"
    sleep 20
  done
  echo "[ERROR] $release could not be installed"
  return 1
}

cert_arn() {
  aws acm list-certificates --region "$AWS_REGION" \
    --query "CertificateSummaryList[?DomainName=='$DOMAIN'].CertificateArn | [0]" --output text
}
