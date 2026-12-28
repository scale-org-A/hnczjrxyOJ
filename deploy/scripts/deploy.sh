#!/usr/bin/env bash

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

# shellcheck disable=SC1091
source "$SCRIPT_DIR/lib/common.sh"
# shellcheck disable=SC1091
source "$SCRIPT_DIR/lib/resource.sh"
# shellcheck disable=SC1091
source "$SCRIPT_DIR/lib/env.sh"
# shellcheck disable=SC1091
source "$SCRIPT_DIR/lib/docker.sh"
# shellcheck disable=SC1091
source "$SCRIPT_DIR/lib/health.sh"

show_help() {
  cat <<EOF
HOJ 部署脚本

用法:
  bash deploy/scripts/deploy.sh init
  bash deploy/scripts/deploy.sh deploy
  bash deploy/scripts/deploy.sh status
  bash deploy/scripts/deploy.sh update
  bash deploy/scripts/deploy.sh logs [service]
  bash deploy/scripts/deploy.sh help

命令说明:
  init    半交互生成 deploy/.env 和初始化 SQL
  deploy  拉取镜像并启动服务
  status  查看容器和健康状态
  update  基于当前 deploy/.env 更新镜像并重启
  logs    查看日志，可选指定服务名
EOF
}

command_init() {
  check_docker_environment
  load_existing_env_defaults
  detect_resource_profile
  collect_deploy_inputs
  prepare_runtime_directories
  render_sql_seed_files
  write_env_file

  log_success "初始化完成，已生成: $ENV_FILE"
  print_resource_summary
  cat <<EOF

站点访问地址: ${SITE_URL}
镜像仓库: ${ACR_REGISTRY}/${ACR_NAMESPACE}
初始化 SQL: ${SQL_OUTPUT_DIR}

下一步执行:
  bash deploy/scripts/deploy.sh deploy
EOF
}

command_deploy() {
  check_docker_environment
  load_env_file
  compose_config_check
  log_info "开始拉取镜像..."
  compose_pull
  log_info "开始启动容器..."
  compose_up
  run_health_checks
}

command_status() {
  check_docker_environment
  load_env_file
  compose_ps
  echo
  run_health_checks
  echo
  print_resource_summary
}

command_update() {
  check_docker_environment
  load_env_file
  compose_config_check
  log_info "拉取最新镜像..."
  compose_pull
  log_info "重新创建容器..."
  compose_up
  run_health_checks
}

command_logs() {
  check_docker_environment
  load_env_file
  compose_logs "${1:-}"
}

main() {
  case "${1:-help}" in
    init)
      command_init
      ;;
    deploy)
      command_deploy
      ;;
    status)
      command_status
      ;;
    update)
      command_update
      ;;
    logs)
      shift || true
      command_logs "${1:-}"
      ;;
    help|--help|-h)
      show_help
      ;;
    *)
      show_help
      exit 1
      ;;
  esac
}

main "$@"
