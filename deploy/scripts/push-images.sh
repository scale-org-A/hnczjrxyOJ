#!/usr/bin/env bash

set -euo pipefail

show_help() {
  cat <<EOF
推送已构建的 HOJ 镜像到镜像仓库

用法:
  bash deploy/scripts/push-images.sh --registry <镜像仓库地址> --namespace <命名空间> --tag <标签> [--images frontend,backend,judgeserver]
EOF
}

REGISTRY=""
NAMESPACE=""
TAG="latest"
IMAGES="frontend,backend,judgeserver"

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
    --images)
      IMAGES="$2"
      shift 2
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

require_cmd() {
  command -v "$1" >/dev/null 2>&1 || {
    echo "缺少命令: $1" >&2
    exit 1
  }
}

ensure_docker_ready() {
  require_cmd docker
  docker info >/dev/null 2>&1 || {
    echo "Docker 服务不可用，请先启动 Docker。" >&2
    exit 1
  }
}

push_one() {
  local image_name="$1"
  local image_ref="${REGISTRY}/${NAMESPACE}/${image_name}:${TAG}"
  docker image inspect "$image_ref" >/dev/null 2>&1 || {
    echo "本地镜像不存在: $image_ref" >&2
    exit 1
  }
  docker push "$image_ref" || {
    echo "推送失败: $image_ref" >&2
    echo "请先执行 docker login ${REGISTRY}，并确认当前账号有对应命名空间推送权限。" >&2
    exit 1
  }
}

ensure_docker_ready

IFS=',' read -r -a selected_images <<<"$IMAGES"
for image in "${selected_images[@]}"; do
  case "$image" in
    frontend)
      push_one "hoj-frontend"
      ;;
    backend)
      push_one "hoj-backend"
      ;;
    judgeserver)
      push_one "hoj-judgeserver"
      ;;
    *)
      echo "未知镜像标识: $image" >&2
      echo "可选值: frontend,backend,judgeserver" >&2
      exit 1
      ;;
  esac
done
