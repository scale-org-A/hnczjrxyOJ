#!/usr/bin/env bash

set -euo pipefail

PROJECT_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"

show_help() {
  cat <<EOF
构建 HOJ 业务镜像

用法:
  bash deploy/scripts/build-images.sh --registry <镜像仓库地址> --namespace <命名空间> --tag <标签> [--platform linux/amd64,linux/arm64] [--push]

示例:
  bash deploy/scripts/build-images.sh --registry ghcr.io --namespace my-org --tag v1.0.0 --push
EOF
}

REGISTRY=""
NAMESPACE=""
TAG="latest"
PLATFORM=""
PUSH="false"

while [[ $# -gt 0 ]]; do
  case "$1" in
    --registry)
      REGISTRY="$2"
      shift 2
      ;;
    --namespace)
      NAMESPACE="$2"
      shift 2
      ;;
    --tag)
      TAG="$2"
      shift 2
      ;;
    --platform)
      PLATFORM="$2"
      shift 2
      ;;
    --push)
      PUSH="true"
      shift
      ;;
    --help|-h)
      show_help
      exit 0
      ;;
    *)
      echo "未知参数: $1" >&2
      show_help
      exit 1
      ;;
  esac
done

[[ -n "$REGISTRY" && -n "$NAMESPACE" ]] || { show_help; exit 1; }
NAMESPACE="${NAMESPACE,,}"

build_one() {
  local dockerfile="$1"
  local image_name="$2"
  local image_ref="${REGISTRY}/${NAMESPACE}/${image_name}:${TAG}"

  if [[ -n "$PLATFORM" ]] && docker buildx version >/dev/null 2>&1; then
    if [[ "$PLATFORM" == *,* && "$PUSH" != "true" ]]; then
      echo "多架构构建请配合 --push 使用。" >&2
      exit 1
    fi
    if [[ "$PUSH" == "true" ]]; then
      docker buildx build --platform "$PLATFORM" -f "$PROJECT_ROOT/$dockerfile" -t "$image_ref" --push "$PROJECT_ROOT"
    else
      docker buildx build --platform "$PLATFORM" -f "$PROJECT_ROOT/$dockerfile" -t "$image_ref" --load "$PROJECT_ROOT"
    fi
  else
    docker build -f "$PROJECT_ROOT/$dockerfile" -t "$image_ref" "$PROJECT_ROOT"
    if [[ "$PUSH" == "true" ]]; then
      docker push "$image_ref"
    fi
  fi
}

build_one "Dockerfile.frontend" "hoj-frontend"
build_one "Dockerfile.backend" "hoj-backend"
build_one "Dockerfile.judgeserver" "hoj-judgeserver"
