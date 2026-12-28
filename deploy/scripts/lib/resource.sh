#!/usr/bin/env bash

detect_cpu_cores() {
  if command -v nproc >/dev/null 2>&1; then
    nproc
    return
  fi
  getconf _NPROCESSORS_ONLN
}

detect_total_mem_mb() {
  awk '/MemTotal/ { printf "%d", $2 / 1024 }' /proc/meminfo
}

detect_arch() {
  case "$(uname -m)" in
    x86_64|amd64)
      printf 'amd64'
      ;;
    aarch64|arm64)
      printf 'arm64'
      ;;
    *)
      uname -m
      ;;
  esac
}

calculate_backend_java_opts() {
  local mem_mb="$1"
  if (( mem_mb < 3000 )); then
    printf '%s' "-server -Xms256m -Xmx512m -Dfile.encoding=UTF-8 -Duser.timezone=Asia/Shanghai"
  elif (( mem_mb < 6000 )); then
    printf '%s' "-server -Xms512m -Xmx1024m -Dfile.encoding=UTF-8 -Duser.timezone=Asia/Shanghai"
  elif (( mem_mb < 12000 )); then
    printf '%s' "-server -Xms1024m -Xmx2048m -Dfile.encoding=UTF-8 -Duser.timezone=Asia/Shanghai"
  else
    printf '%s' "-server -Xms2048m -Xmx4096m -Dfile.encoding=UTF-8 -Duser.timezone=Asia/Shanghai"
  fi
}

calculate_judge_java_opts() {
  local mem_mb="$1"
  if (( mem_mb < 3000 )); then
    printf '%s' "-server -Xms256m -Xmx512m -Dfile.encoding=UTF-8 -Duser.timezone=Asia/Shanghai"
  elif (( mem_mb < 6000 )); then
    printf '%s' "-server -Xms512m -Xmx1024m -Dfile.encoding=UTF-8 -Duser.timezone=Asia/Shanghai"
  elif (( mem_mb < 12000 )); then
    printf '%s' "-server -Xms1024m -Xmx1536m -Dfile.encoding=UTF-8 -Duser.timezone=Asia/Shanghai"
  else
    printf '%s' "-server -Xms1024m -Xmx2048m -Dfile.encoding=UTF-8 -Duser.timezone=Asia/Shanghai"
  fi
}

detect_resource_profile() {
  CPU_CORES="$(detect_cpu_cores)"
  TOTAL_MEM_MB="$(detect_total_mem_mb)"
  ARCH="$(detect_arch)"
  BACKEND_JAVA_OPTS="$(calculate_backend_java_opts "$TOTAL_MEM_MB")"
  JUDGESERVER_JAVA_OPTS="$(calculate_judge_java_opts "$TOTAL_MEM_MB")"
  MAX_TASK_NUM="$CPU_CORES"
  REMOTE_JUDGE_MAX_TASK_NUM="$(( CPU_CORES * 2 ))"
  PARALLEL_TASK="$CPU_CORES"

  if (( CPU_CORES < 2 || TOTAL_MEM_MB < 2048 )); then
    log_warn "检测到当前机器资源较低，仅建议用于测试环境。"
  fi
}
