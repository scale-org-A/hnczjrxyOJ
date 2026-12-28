#!/usr/bin/env bash

PROJECT_ROOT="${PROJECT_ROOT:-$(cd "$(dirname "${BASH_SOURCE[0]}")/../../.." && pwd)}"
DEPLOY_DIR="${DEPLOY_DIR:-$PROJECT_ROOT/deploy}"
COMPOSE_FILE="${COMPOSE_FILE:-$DEPLOY_DIR/compose/docker-compose.yml}"
ENV_EXAMPLE_FILE="${ENV_EXAMPLE_FILE:-$DEPLOY_DIR/compose/.env.example}"
ENV_FILE="${ENV_FILE:-$DEPLOY_DIR/.env}"
GENERATED_DIR="${GENERATED_DIR:-$DEPLOY_DIR/generated}"
SQL_OUTPUT_DIR="${SQL_OUTPUT_DIR:-$GENERATED_DIR/sql}"

if [[ -t 1 ]]; then
  RED='\033[0;31m'
  GREEN='\033[0;32m'
  YELLOW='\033[1;33m'
  BLUE='\033[0;34m'
  NC='\033[0m'
else
  RED=''
  GREEN=''
  YELLOW=''
  BLUE=''
  NC=''
fi

log_info() {
  printf "%b[INFO]%b %s\n" "$BLUE" "$NC" "$*"
}

log_success() {
  printf "%b[OK]%b %s\n" "$GREEN" "$NC" "$*"
}

log_warn() {
  printf "%b[WARN]%b %s\n" "$YELLOW" "$NC" "$*"
}

log_error() {
  printf "%b[ERROR]%b %s\n" "$RED" "$NC" "$*" >&2
}

die() {
  log_error "$*"
  exit 1
}

require_cmd() {
  command -v "$1" >/dev/null 2>&1 || die "缺少命令: $1"
}

ensure_dir() {
  mkdir -p "$1"
}

random_secret() {
  local length="${1:-40}"
  tr -dc 'A-Za-z0-9' </dev/urandom | head -c "$length"
}

escape_sql_literal() {
  local value="${1//\\/\\\\}"
  value="${value//\'/\'\'}"
  printf '%s' "$value"
}

yaml_quote() {
  local value="${1//\\/\\\\}"
  value="${value//\"/\\\"}"
  printf '"%s"' "$value"
}

env_quote() {
  local value="${1//\\/\\\\}"
  value="${value//\"/\\\"}"
  printf '"%s"' "$value"
}

upsert_env_value() {
  local file="$1"
  local key="$2"
  local value="$3"
  local quoted_value

  quoted_value="$(env_quote "$value")"

  if grep -q "^${key}=" "$file"; then
    sed -i "s#^${key}=.*#${key}=${quoted_value}#" "$file"
  else
    printf '\n%s=%s\n' "$key" "$quoted_value" >>"$file"
  fi
}

load_env_file() {
  [[ -f "$ENV_FILE" ]] || die "未找到部署配置文件: $ENV_FILE，请先执行 init"
  set -a
  # shellcheck disable=SC1090
  source "$ENV_FILE"
  set +a
}

load_existing_env_defaults() {
  if [[ -f "$ENV_FILE" ]]; then
    set -a
    # shellcheck disable=SC1090
    source "$ENV_FILE"
    set +a
  fi
}

print_resource_summary() {
  cat <<EOF
CPU 核数: ${CPU_CORES}
内存大小: ${TOTAL_MEM_MB} MB
系统架构: ${ARCH}
后端 JVM: ${BACKEND_JAVA_OPTS}
判题 JVM: ${JUDGESERVER_JAVA_OPTS}
判题并发: MAX_TASK_NUM=${MAX_TASK_NUM}, REMOTE_JUDGE_MAX_TASK_NUM=${REMOTE_JUDGE_MAX_TASK_NUM}, PARALLEL_TASK=${PARALLEL_TASK}
EOF
}
