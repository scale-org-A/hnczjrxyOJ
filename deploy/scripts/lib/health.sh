#!/usr/bin/env bash

wait_for_command() {
  local name="$1"
  local command_string="$2"
  local attempts="${3:-30}"
  local interval="${4:-5}"
  local count=1

  while (( count <= attempts )); do
    if eval "$command_string" >/dev/null 2>&1; then
      log_success "$name 检查通过"
      return 0
    fi
    sleep "$interval"
    ((count++))
  done

  log_error "$name 检查失败"
  return 1
}

run_health_checks() {
  local base_url="${SITE_URL:-http://127.0.0.1}"

  wait_for_command "MySQL" "compose exec -T mysql sh -lc \"mysqladmin ping -h localhost -uroot -p'${MYSQL_ROOT_PASSWORD}' --silent\"" 30 5 || return 1
  wait_for_command "Redis" "compose exec -T redis sh -lc \"if [ -n '${REDIS_PASSWORD}' ]; then redis-cli -a '${REDIS_PASSWORD}' ping | grep -q PONG; else redis-cli ping | grep -q PONG; fi\"" 30 3 || return 1
  wait_for_command "Nacos" "curl -fsS http://127.0.0.1:${NACOS_PORT}/nacos/actuator/health >/dev/null" 30 5 || return 1
  wait_for_command "Backend" "curl -s http://127.0.0.1:${BACKEND_PORT}/actuator/health >/dev/null" 30 5 || return 1
  wait_for_command "Frontend" "curl -fsS http://127.0.0.1:${WEB_PORT}/ >/dev/null" 30 5 || return 1
  wait_for_command "JudgeServer" "curl -s http://127.0.0.1:${JUDGE_PORT}/actuator/health >/dev/null" 30 5 || return 1

  log_success "全部服务健康检查通过，可通过 ${base_url} 访问前端。"
}
