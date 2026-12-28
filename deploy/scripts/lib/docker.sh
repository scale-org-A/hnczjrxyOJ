#!/usr/bin/env bash

docker_cmd() {
  local docker_bin="${DOCKER_BIN:-docker}"

  if [[ "${DOCKER_USE_SUDO:-false}" == "true" ]]; then
    sudo -n "$docker_bin" "$@"
    return
  fi

  "$docker_bin" "$@"
}

compose() {
  docker_cmd compose -f "$COMPOSE_FILE" --env-file "$ENV_FILE" "$@"
}

check_docker_environment() {
  require_cmd "${DOCKER_BIN:-docker}"
  if [[ "${DOCKER_USE_SUDO:-false}" == "true" ]]; then
    require_cmd sudo
  fi
  docker_cmd info >/dev/null 2>&1 || die "Docker 服务不可用，请先启动 Docker。"
  docker_cmd compose version >/dev/null 2>&1 || die "当前环境缺少 docker compose v2。"
}

compose_config_check() {
  compose config >/dev/null
}

compose_pull() {
  if ! compose pull; then
    die "镜像拉取失败，请确认镜像仓库地址、标签是否正确，并先执行 docker login ${ACR_REGISTRY}"
  fi
}

compose_up() {
  compose up -d
}

compose_ps() {
  compose ps
}

compose_logs() {
  if [[ -n "${1:-}" ]]; then
    compose logs -f "$1"
    return
  fi
  compose logs -f
}
