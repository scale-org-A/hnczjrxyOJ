#!/usr/bin/env bash

load_target_env_file() {
  TARGET_ENV_FILE="${1:-}"
  [[ -n "$TARGET_ENV_FILE" ]] || die "缺少目标配置文件路径。"
  [[ -f "$TARGET_ENV_FILE" ]] || die "未找到目标配置文件: $TARGET_ENV_FILE"

  set -a
  # shellcheck disable=SC1090
  source "$TARGET_ENV_FILE"
  set +a

  DEPLOY_PORT="${DEPLOY_PORT:-22}"
  DEPLOY_REMOTE="${DEPLOY_REMOTE:-origin}"
  DEPLOY_REF="${DEPLOY_REF:-main}"
  SYNC_REPO="${SYNC_REPO:-true}"
  DOCKER_USE_SUDO="${DOCKER_USE_SUDO:-false}"
  ACR_NAMESPACE="${ACR_NAMESPACE,,}"
}

validate_target_env() {
  local missing=()

  for key in DEPLOY_HOST DEPLOY_USER DEPLOY_PATH ACR_REGISTRY ACR_NAMESPACE IMAGE_TAG; do
    if [[ -z "${!key:-}" ]]; then
      missing+=("$key")
    fi
  done

  if [[ ${#missing[@]} -gt 0 ]]; then
    die "目标配置缺少必要字段: ${missing[*]}"
  fi

  [[ "$DEPLOY_HOST" != "your-server-ip" ]] || die "请先把 DEPLOY_HOST 改成真实服务器地址。"
  [[ "$DEPLOY_USER" != "your-ssh-user" ]] || die "请先把 DEPLOY_USER 改成真实服务器用户名。"
  [[ "$ACR_NAMESPACE" != "your-github-user" ]] || die "请先把 ACR_NAMESPACE 改成真实镜像命名空间。"
}

write_target_github_output() {
  local output_file="$1"

  {
    printf 'deploy_host<<__EOF__\n%s\n__EOF__\n' "$DEPLOY_HOST"
    printf 'deploy_port<<__EOF__\n%s\n__EOF__\n' "$DEPLOY_PORT"
    printf 'deploy_user<<__EOF__\n%s\n__EOF__\n' "$DEPLOY_USER"
    printf 'deploy_path<<__EOF__\n%s\n__EOF__\n' "$DEPLOY_PATH"
    printf 'deploy_remote<<__EOF__\n%s\n__EOF__\n' "$DEPLOY_REMOTE"
    printf 'deploy_ref<<__EOF__\n%s\n__EOF__\n' "$DEPLOY_REF"
    printf 'sync_repo<<__EOF__\n%s\n__EOF__\n' "$SYNC_REPO"
    printf 'docker_use_sudo<<__EOF__\n%s\n__EOF__\n' "$DOCKER_USE_SUDO"
    printf 'acr_registry<<__EOF__\n%s\n__EOF__\n' "$ACR_REGISTRY"
    printf 'acr_namespace<<__EOF__\n%s\n__EOF__\n' "$ACR_NAMESPACE"
    printf 'image_tag<<__EOF__\n%s\n__EOF__\n' "$IMAGE_TAG"
  } >>"$output_file"
}
