#!/usr/bin/env bash

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

# shellcheck disable=SC1091
source "$SCRIPT_DIR/lib/common.sh"
# shellcheck disable=SC1091
source "$SCRIPT_DIR/lib/target.sh"

show_help() {
  cat <<EOF
导出 deploy target 配置

用法:
  bash deploy/scripts/export-target-env.sh <target-env-file> [--github-output <path>]
EOF
}

TARGET_FILE="${1:-}"
OUTPUT_MODE="stdout"
GITHUB_OUTPUT_FILE=""

if [[ -z "$TARGET_FILE" ]]; then
  show_help
  exit 1
fi

if [[ "${2:-}" == "--github-output" ]]; then
  GITHUB_OUTPUT_FILE="${3:-}"
  [[ -n "$GITHUB_OUTPUT_FILE" ]] || die "--github-output 需要提供输出文件路径。"
  OUTPUT_MODE="github"
elif [[ -n "${2:-}" ]]; then
  show_help
  exit 1
fi

load_target_env_file "$TARGET_FILE"
validate_target_env

if [[ "$OUTPUT_MODE" == "github" ]]; then
  write_target_github_output "$GITHUB_OUTPUT_FILE"
  exit 0
fi

cat <<EOF
DEPLOY_HOST=$DEPLOY_HOST
DEPLOY_PORT=$DEPLOY_PORT
DEPLOY_USER=$DEPLOY_USER
DEPLOY_PATH=$DEPLOY_PATH
DEPLOY_REMOTE=$DEPLOY_REMOTE
DEPLOY_REF=$DEPLOY_REF
SYNC_REPO=$SYNC_REPO
DOCKER_USE_SUDO=$DOCKER_USE_SUDO
ACR_REGISTRY=$ACR_REGISTRY
ACR_NAMESPACE=$ACR_NAMESPACE
IMAGE_TAG=$IMAGE_TAG
EOF
