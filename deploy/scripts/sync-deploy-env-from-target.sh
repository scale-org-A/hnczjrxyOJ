#!/usr/bin/env bash

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

# shellcheck disable=SC1091
source "$SCRIPT_DIR/lib/common.sh"
# shellcheck disable=SC1091
source "$SCRIPT_DIR/lib/target.sh"

show_help() {
  cat <<EOF
把目标配置中的镜像字段同步到 deploy/.env

用法:
  bash deploy/scripts/sync-deploy-env-from-target.sh <target-env-file>
EOF
}

TARGET_FILE="${1:-}"
if [[ -z "$TARGET_FILE" ]]; then
  show_help
  exit 1
fi

load_target_env_file "$TARGET_FILE"
validate_target_env

[[ -f "$ENV_FILE" ]] || die "未找到部署配置文件: $ENV_FILE，请先在服务器执行 bash deploy/scripts/deploy.sh init"

upsert_env_value "$ENV_FILE" "ACR_REGISTRY" "$ACR_REGISTRY"
upsert_env_value "$ENV_FILE" "ACR_NAMESPACE" "$ACR_NAMESPACE"
upsert_env_value "$ENV_FILE" "IMAGE_TAG" "$IMAGE_TAG"

log_success "已同步 deploy target 到 $ENV_FILE"
