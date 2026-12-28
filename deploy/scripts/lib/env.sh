#!/usr/bin/env bash

prompt_value() {
  local prompt="$1"
  local default_value="$2"
  local result

  if [[ -n "$default_value" ]]; then
    read -r -p "$prompt [$default_value]: " result
    result="${result:-$default_value}"
  else
    read -r -p "$prompt: " result
    while [[ -z "$result" ]]; do
      read -r -p "$prompt: " result
    done
  fi

  printf '%s' "$result"
}

prompt_boolean() {
  local prompt="$1"
  local default_value="$2"
  local tip="y/N"
  local result

  if [[ "$default_value" == "true" ]]; then
    tip="Y/n"
  fi

  read -r -p "$prompt [$tip]: " result
  result="$(printf '%s' "${result:-}" | tr '[:upper:]' '[:lower:]')"

  if [[ -z "$result" ]]; then
    printf '%s' "$default_value"
    return
  fi

  case "$result" in
    y|yes|true|1)
      printf 'true'
      ;;
    n|no|false|0)
      printf 'false'
      ;;
    *)
      printf '%s' "$default_value"
      ;;
  esac
}

csv_to_yaml_list() {
  local csv="$1"
  local indent="$2"
  local indent_spaces
  indent_spaces="$(printf '%*s' "$indent" '')"

  if [[ -z "$csv" ]]; then
    printf ' []'
    return
  fi

  printf '\n'
  IFS=',' read -r -a items <<<"$csv"
  for item in "${items[@]}"; do
    item="$(printf '%s' "$item" | sed 's/^[[:space:]]*//;s/[[:space:]]*$//')"
    printf '%s- %s\n' "$indent_spaces" "$(yaml_quote "$item")"
  done
}

collect_deploy_inputs() {
  SITE_PROTOCOL="$(prompt_value "站点协议(http/https)" "${SITE_PROTOCOL:-http}")"
  SITE_HOST="$(prompt_value "站点访问域名或公网 IP" "${SITE_HOST:-127.0.0.1}")"
  SITE_URL="${SITE_PROTOCOL}://${SITE_HOST}"

  ACR_REGISTRY="$(prompt_value "镜像仓库地址(支持 ghcr.io / ACR)" "${ACR_REGISTRY:-ghcr.io}")"
  ACR_NAMESPACE="$(prompt_value "镜像命名空间(GitHub 用户名/组织名或仓库命名空间)" "${ACR_NAMESPACE:-your-github-user}")"
  IMAGE_TAG="$(prompt_value "镜像标签" "${IMAGE_TAG:-latest}")"

  HOJ_DATA_DIR="$(prompt_value "宿主机数据目录" "${HOJ_DATA_DIR:-/hoj}")"

  MYSQL_ROOT_PASSWORD="$(prompt_value "MySQL root 密码" "${MYSQL_ROOT_PASSWORD:-$(random_secret 16)}")"
  REDIS_PASSWORD="$(prompt_value "Redis 密码" "${REDIS_PASSWORD:-$(random_secret 16)}")"

  Nacos_tip="Nacos 登录用户名"
  NACOS_USERNAME="$(prompt_value "$Nacos_tip" "${NACOS_USERNAME:-nacos}")"
  NACOS_PASSWORD="$(prompt_value "Nacos 登录密码(官方镜像首次部署通常为 nacos)" "${NACOS_PASSWORD:-nacos}")"

  JWT_TOKEN_SECRET="${JWT_TOKEN_SECRET:-$(random_secret 40)}"
  JUDGE_TOKEN="${JUDGE_TOKEN:-$(random_secret 40)}"
  NACOS_AUTH_TOKEN="${NACOS_AUTH_TOKEN:-$(random_secret 64)}"

  OPEN_REMOTE_JUDGE="$(prompt_boolean "是否启用远程判题" "${OPEN_REMOTE_JUDGE:-true}")"
  EMAIL_ENABLED="$(prompt_boolean "是否启用邮件配置" "${EMAIL_ENABLED:-false}")"

  if [[ "$EMAIL_ENABLED" == "true" ]]; then
    EMAIL_SERVER_HOST="$(prompt_value "SMTP 地址" "${EMAIL_SERVER_HOST:-smtp.qq.com}")"
    EMAIL_SERVER_PORT="$(prompt_value "SMTP 端口" "${EMAIL_SERVER_PORT:-465}")"
    EMAIL_USERNAME="$(prompt_value "邮箱账号" "${EMAIL_USERNAME:-}")"
    EMAIL_PASSWORD="$(prompt_value "邮箱授权码/密码" "${EMAIL_PASSWORD:-}")"
    EMAIL_SSL="$(prompt_boolean "是否启用 SMTP SSL" "${EMAIL_SSL:-true}")"
  fi

  SITE_NAME="$(prompt_value "站点名称" "${SITE_NAME:-河南财政金融学院OJ系统}")"
  SITE_SHORT_NAME="$(prompt_value "站点简称" "${SITE_SHORT_NAME:-$SITE_NAME}")"
  SITE_DESCRIPTION="$(prompt_value "站点描述" "${SITE_DESCRIPTION:-$SITE_NAME}")"
  PROJECT_NAME="$(prompt_value "页脚项目名" "${PROJECT_NAME:-$SITE_NAME}")"
  PROJECT_URL="$(prompt_value "页脚项目链接" "${PROJECT_URL:-https://www.hafu.edu.cn}")"
  RECORD_NAME="$(prompt_value "备案名称(可留空)" "${RECORD_NAME:-}")"
  RECORD_URL="$(prompt_value "备案链接(可留空)" "${RECORD_URL:-}")"

  HDU_ACCOUNT_USERNAME_LIST="$(prompt_value "HDU 账号列表(逗号分隔，可留空)" "${HDU_ACCOUNT_USERNAME_LIST:-}")"
  HDU_ACCOUNT_PASSWORD_LIST="$(prompt_value "HDU 密码列表(逗号分隔，可留空)" "${HDU_ACCOUNT_PASSWORD_LIST:-}")"
  CF_ACCOUNT_USERNAME_LIST="$(prompt_value "Codeforces 账号列表(逗号分隔，可留空)" "${CF_ACCOUNT_USERNAME_LIST:-}")"
  CF_ACCOUNT_PASSWORD_LIST="$(prompt_value "Codeforces 密码列表(逗号分隔，可留空)" "${CF_ACCOUNT_PASSWORD_LIST:-}")"

  WEB_PORT="${WEB_PORT:-80}"
  BACKEND_PORT="${BACKEND_PORT:-6688}"
  MYSQL_PORT="${MYSQL_PORT:-3306}"
  REDIS_PORT="${REDIS_PORT:-6379}"
  NACOS_PORT="${NACOS_PORT:-8848}"
  NACOS_GRPC_PORT="${NACOS_GRPC_PORT:-9848}"
  NACOS_URL="${NACOS_URL:-nacos:8848}"
  JUDGE_PORT="${JUDGE_PORT:-8088}"
  JUDGE_SERVER_NAME="${JUDGE_SERVER_NAME:-judge-1}"
  JUDGE_SERVER_IP="${JUDGE_SERVER_IP:--1}"
  SQL_INIT_DIR="$DEPLOY_DIR/generated/sql"
}

prepare_runtime_directories() {
  ensure_dir "$SQL_OUTPUT_DIR"
  ensure_dir "$HOJ_DATA_DIR/mysql/data"
  ensure_dir "$HOJ_DATA_DIR/redis/data"
  ensure_dir "$HOJ_DATA_DIR/nacos/data"
  ensure_dir "$HOJ_DATA_DIR/nacos/logs"
  ensure_dir "$HOJ_DATA_DIR/backend/log"
  ensure_dir "$HOJ_DATA_DIR/frontend/log"
  ensure_dir "$HOJ_DATA_DIR/judge/log"
  ensure_dir "$HOJ_DATA_DIR/judge/run"
  ensure_dir "$HOJ_DATA_DIR/judge/spj"
  ensure_dir "$HOJ_DATA_DIR/uploads"
  ensure_dir "$HOJ_DATA_DIR/testcase"
  ensure_dir "$HOJ_DATA_DIR/sandbox"
}

render_sql_seed_files() {
  rm -rf "$SQL_OUTPUT_DIR"
  ensure_dir "$SQL_OUTPUT_DIR"

  cp "$PROJECT_ROOT/sqlAndsetting/hoj.sql" "$SQL_OUTPUT_DIR/01-hoj.sql"
  cp "$PROJECT_ROOT/sqlAndsetting/nacos.sql" "$SQL_OUTPUT_DIR/02-nacos.sql"
  if [[ -f "$PROJECT_ROOT/sqlAndsetting/hoj-update.sql" ]]; then
    cp "$PROJECT_ROOT/sqlAndsetting/hoj-update.sql" "$SQL_OUTPUT_DIR/03-hoj-update.sql"
  fi

  local hoj_prod_content hoj_dev_content hoj_web_content hoj_switch_content
  local escaped_prod escaped_dev escaped_web escaped_switch

  hoj_prod_content=$(cat <<EOF
hoj:
  jwt:
    secret: ${JWT_TOKEN_SECRET}
    expire: ${JWT_TOKEN_EXPIRE:-86400}
    checkRefreshExpire: ${JWT_TOKEN_FRESH_EXPIRE:-43200}
    header: token
  judge:
    token: ${JUDGE_TOKEN}
  db:
    host: mysql
    public-host: mysql
    public-port: 3306
    port: 3306
    name: hoj
    username: root
    password: ${MYSQL_ROOT_PASSWORD}
  mail:
    ssl: ${EMAIL_SSL:-true}
    username: ${EMAIL_USERNAME:-}
    password: ${EMAIL_PASSWORD:-}
    host: ${EMAIL_SERVER_HOST:-smtp.qq.com}
    port: ${EMAIL_SERVER_PORT:-465}
    background-img: ${EMAIL_BG_IMG:-https://cdn.jsdelivr.net/gh/HimitZH/CDN/images/HCODE.png}
  redis:
    host: redis
    port: 6379
    password: ${REDIS_PASSWORD}
EOF
)

  hoj_dev_content=$(cat <<EOF
hoj:
  jwt:
    secret: ${JWT_TOKEN_SECRET}
    expire: ${JWT_TOKEN_EXPIRE:-86400}
    checkRefreshExpire: ${JWT_TOKEN_FRESH_EXPIRE:-43200}
    header: token
  judge:
    token: ${JUDGE_TOKEN}
  db:
    host: mysql
    public-host: mysql
    public-port: 3306
    port: 3306
    name: hoj
    username: root
    password: ${MYSQL_ROOT_PASSWORD}
  mail:
    ssl: ${EMAIL_SSL:-true}
    username: ${EMAIL_USERNAME:-}
    password: ${EMAIL_PASSWORD:-}
    host: ${EMAIL_SERVER_HOST:-smtp.qq.com}
    port: ${EMAIL_SERVER_PORT:-465}
    background-img: ${EMAIL_BG_IMG:-https://cdn.jsdelivr.net/gh/HimitZH/CDN/images/HCODE.png}
  redis:
    host: redis
    port: 6379
    password: ${REDIS_PASSWORD}
EOF
)

  hoj_web_content=$(cat <<EOF
emailUsername: ${EMAIL_USERNAME:-}
emailPassword: ${EMAIL_PASSWORD:-}
emailHost: ${EMAIL_SERVER_HOST:-smtp.qq.com}
emailPort: ${EMAIL_SERVER_PORT:-465}
emailSsl: ${EMAIL_SSL:-true}
emailBGImg: ${EMAIL_BG_IMG:-https://cdn.jsdelivr.net/gh/HimitZH/CDN/images/HCODE.png}
baseUrl: ${SITE_URL}
name: ${SITE_NAME}
shortName: ${SITE_SHORT_NAME}
description: ${SITE_DESCRIPTION}
register: ${SITE_REGISTER:-true}
recordName: ${RECORD_NAME}
recordUrl: ${RECORD_URL}
projectName: ${PROJECT_NAME}
projectUrl: ${PROJECT_URL}
EOF
)

  hoj_switch_content=$(cat <<EOF
hduUsernameList:$(csv_to_yaml_list "${HDU_ACCOUNT_USERNAME_LIST:-}" 2)
hduPasswordList:$(csv_to_yaml_list "${HDU_ACCOUNT_PASSWORD_LIST:-}" 2)
cfUsernameList:$(csv_to_yaml_list "${CF_ACCOUNT_USERNAME_LIST:-}" 2)
cfPasswordList:$(csv_to_yaml_list "${CF_ACCOUNT_PASSWORD_LIST:-}" 2)
pojUsernameList:$(csv_to_yaml_list "${POJ_ACCOUNT_USERNAME_LIST:-}" 2)
pojPasswordList:$(csv_to_yaml_list "${POJ_ACCOUNT_PASSWORD_LIST:-}" 2)
atcoderUsernameList:$(csv_to_yaml_list "${ATCODER_ACCOUNT_USERNAME_LIST:-}" 2)
atcoderPasswordList:$(csv_to_yaml_list "${ATCODER_ACCOUNT_PASSWORD_LIST:-}" 2)
spojUsernameList:$(csv_to_yaml_list "${SPOJ_ACCOUNT_USERNAME_LIST:-}" 2)
spojPasswordList:$(csv_to_yaml_list "${SPOJ_ACCOUNT_PASSWORD_LIST:-}" 2)
libreojUsernameList:$(csv_to_yaml_list "${LIBREOJ_ACCOUNT_USERNAME_LIST:-}" 2)
libreojPasswordList:$(csv_to_yaml_list "${LIBREOJ_ACCOUNT_PASSWORD_LIST:-}" 2)
openPublicDiscussion: true
openGroupDiscussion: true
openContestComment: true
openPublicJudge: true
openGroupJudge: true
openContestJudge: true
hideNonContestSubmissionCode: false
defaultSubmitInterval: 8
defaultCreateGroupDailyLimit: 2
defaultCreateGroupLimit: 5
defaultCreateGroupACInitValue: 20
defaultCreateDiscussionDailyLimit: 5
defaultCreateDiscussionACInitValue: 10
defaultCreateCommentACInitValue: 10
EOF
)

  escaped_prod="$(escape_sql_literal "$hoj_prod_content")"
  escaped_dev="$(escape_sql_literal "$hoj_dev_content")"
  escaped_web="$(escape_sql_literal "$hoj_web_content")"
  escaped_switch="$(escape_sql_literal "$hoj_switch_content")"

  cat >"$SQL_OUTPUT_DIR/99-generated-config.sql" <<EOF
USE \`nacos\`;

DELETE FROM config_info WHERE data_id IN ('hoj-prod.yml', 'hoj-dev.yml', 'hoj-web.yml', 'hoj-switch.yml') AND group_id='DEFAULT_GROUP';

INSERT INTO config_info
  (id, data_id, group_id, content, md5, gmt_create, gmt_modified, src_user, src_ip, app_name, tenant_id, c_desc, c_use, effect, type, c_schema)
VALUES
  (1001, 'hoj-prod.yml', 'DEFAULT_GROUP', '${escaped_prod}', MD5('${escaped_prod}'), NOW(), NOW(), NULL, '127.0.0.1', '', '', 'HOJ generated prod config', '', '', 'yaml', ''),
  (1002, 'hoj-dev.yml', 'DEFAULT_GROUP', '${escaped_dev}', MD5('${escaped_dev}'), NOW(), NOW(), NULL, '127.0.0.1', '', '', 'HOJ generated dev config', '', '', 'yaml', ''),
  (1003, 'hoj-web.yml', 'DEFAULT_GROUP', '${escaped_web}', MD5('${escaped_web}'), NOW(), NOW(), NULL, '127.0.0.1', '', '', 'HOJ generated web config', '', '', 'yaml', ''),
  (1004, 'hoj-switch.yml', 'DEFAULT_GROUP', '${escaped_switch}', MD5('${escaped_switch}'), NOW(), NOW(), NULL, '127.0.0.1', '', '', 'HOJ generated switch config', '', '', 'yaml', '');
EOF
}

write_env_file() {
  cat >"$ENV_FILE" <<EOF
COMPOSE_PROJECT_NAME="hoj"

SITE_PROTOCOL="${SITE_PROTOCOL}"
SITE_HOST="${SITE_HOST}"
SITE_URL="${SITE_URL}"

ACR_REGISTRY="${ACR_REGISTRY}"
ACR_NAMESPACE="${ACR_NAMESPACE}"
IMAGE_TAG="${IMAGE_TAG}"

HOJ_DATA_DIR="${HOJ_DATA_DIR}"
SQL_INIT_DIR="${SQL_INIT_DIR}"

WEB_PORT=${WEB_PORT}
BACKEND_PORT=${BACKEND_PORT}
MYSQL_PORT=${MYSQL_PORT}
REDIS_PORT=${REDIS_PORT}
NACOS_PORT=${NACOS_PORT}
NACOS_GRPC_PORT=${NACOS_GRPC_PORT}
JUDGE_PORT=${JUDGE_PORT}

MYSQL_ROOT_PASSWORD="${MYSQL_ROOT_PASSWORD}"
REDIS_PASSWORD="${REDIS_PASSWORD}"

NACOS_USERNAME="${NACOS_USERNAME}"
NACOS_PASSWORD="${NACOS_PASSWORD}"
NACOS_URL="${NACOS_URL}"
NACOS_AUTH_ENABLE=${NACOS_AUTH_ENABLE:-true}
NACOS_AUTH_TOKEN="${NACOS_AUTH_TOKEN}"
NACOS_AUTH_IDENTITY_KEY="${NACOS_AUTH_IDENTITY_KEY:-serverIdentity}"
NACOS_AUTH_IDENTITY_VALUE="${NACOS_AUTH_IDENTITY_VALUE:-security}"

JWT_TOKEN_SECRET="${JWT_TOKEN_SECRET}"
JUDGE_TOKEN="${JUDGE_TOKEN}"
JWT_TOKEN_EXPIRE=${JWT_TOKEN_EXPIRE:-86400}
JWT_TOKEN_FRESH_EXPIRE=${JWT_TOKEN_FRESH_EXPIRE:-43200}

BACKEND_JAVA_OPTS="$(printf '%s' "$BACKEND_JAVA_OPTS")"
JUDGESERVER_JAVA_OPTS="$(printf '%s' "$JUDGESERVER_JAVA_OPTS")"

JUDGE_SERVER_NAME="${JUDGE_SERVER_NAME}"
JUDGE_SERVER_IP="${JUDGE_SERVER_IP}"
MAX_TASK_NUM=${MAX_TASK_NUM}
REMOTE_JUDGE_MAX_TASK_NUM=${REMOTE_JUDGE_MAX_TASK_NUM}
PARALLEL_TASK=${PARALLEL_TASK}
OPEN_REMOTE_JUDGE=${OPEN_REMOTE_JUDGE}

EMAIL_ENABLED=${EMAIL_ENABLED}
EMAIL_SERVER_HOST="${EMAIL_SERVER_HOST:-smtp.qq.com}"
EMAIL_SERVER_PORT=${EMAIL_SERVER_PORT:-465}
EMAIL_USERNAME="${EMAIL_USERNAME:-}"
EMAIL_PASSWORD="${EMAIL_PASSWORD:-}"
EMAIL_SSL=${EMAIL_SSL:-true}
EMAIL_BG_IMG="${EMAIL_BG_IMG:-https://cdn.jsdelivr.net/gh/HimitZH/CDN/images/HCODE.png}"

SITE_NAME="${SITE_NAME}"
SITE_SHORT_NAME="${SITE_SHORT_NAME}"
SITE_DESCRIPTION="${SITE_DESCRIPTION}"
SITE_REGISTER=${SITE_REGISTER:-true}
RECORD_NAME="${RECORD_NAME}"
RECORD_URL="${RECORD_URL}"
PROJECT_NAME="${PROJECT_NAME}"
PROJECT_URL="${PROJECT_URL}"

HDU_ACCOUNT_USERNAME_LIST="${HDU_ACCOUNT_USERNAME_LIST:-}"
HDU_ACCOUNT_PASSWORD_LIST="${HDU_ACCOUNT_PASSWORD_LIST:-}"
CF_ACCOUNT_USERNAME_LIST="${CF_ACCOUNT_USERNAME_LIST:-}"
CF_ACCOUNT_PASSWORD_LIST="${CF_ACCOUNT_PASSWORD_LIST:-}"
POJ_ACCOUNT_USERNAME_LIST="${POJ_ACCOUNT_USERNAME_LIST:-}"
POJ_ACCOUNT_PASSWORD_LIST="${POJ_ACCOUNT_PASSWORD_LIST:-}"
ATCODER_ACCOUNT_USERNAME_LIST="${ATCODER_ACCOUNT_USERNAME_LIST:-}"
ATCODER_ACCOUNT_PASSWORD_LIST="${ATCODER_ACCOUNT_PASSWORD_LIST:-}"
SPOJ_ACCOUNT_USERNAME_LIST="${SPOJ_ACCOUNT_USERNAME_LIST:-}"
SPOJ_ACCOUNT_PASSWORD_LIST="${SPOJ_ACCOUNT_PASSWORD_LIST:-}"
LIBREOJ_ACCOUNT_USERNAME_LIST="${LIBREOJ_ACCOUNT_USERNAME_LIST:-}"
LIBREOJ_ACCOUNT_PASSWORD_LIST="${LIBREOJ_ACCOUNT_PASSWORD_LIST:-}"
FORCED_UPDATE_REMOTE_JUDGE_ACCOUNT=${FORCED_UPDATE_REMOTE_JUDGE_ACCOUNT:-false}
EOF
}
