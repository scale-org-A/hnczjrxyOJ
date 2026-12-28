#!/bin/bash
# HOJ 判题服务启动脚本
# 自动检测服务器资源并动态调整 JVM 参数

set -e

# 颜色输出
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m'

log_info() {
    echo -e "${GREEN}[INFO]${NC} $1"
}

log_warn() {
    echo -e "${YELLOW}[WARN]${NC} $1"
}

log_error() {
    echo -e "${RED}[ERROR]${NC} $1"
}

# 启动沙盒服务
start_sandbox() {
    local sandbox_bin=""

    # 查找沙盒二进制文件
    if [ -x "/usr/bin/gojudge" ]; then
        sandbox_bin="/usr/bin/gojudge"
    elif [ -x "/usr/bin/sandbox" ]; then
        sandbox_bin="/usr/bin/sandbox"
    elif [ -x "/usr/local/bin/go-judge" ]; then
        sandbox_bin="/usr/local/bin/go-judge"
    fi

    if [ -z "$sandbox_bin" ]; then
        log_error "未找到沙盒二进制文件！"
        log_error "请确保已安装 go-judge 到 /usr/bin/gojudge 或 /usr/bin/sandbox"
        return 1
    fi

    log_info "找到沙盒二进制文件: $sandbox_bin"

    # 创建必要的目录
    mkdir -p /hoj/sandbox/tmp
    mkdir -p /hoj/judge/run

    # 启动 go-judge 沙盒服务
    log_info "正在启动沙盒服务..."

    # go-judge 需要特权模式运行
    $sandbox_bin \
        -src-prefix "/hoj/sandbox" \
        -dir "/hoj/judge/run" \
        -parallelism 4 \
        -http-addr "localhost:5050" \
        > /hoj/log/judgeserver/sandbox.log 2>&1 &

    local sandbox_pid=$!
    sleep 2

    # 验证沙盒服务是否启动成功
    if kill -0 $sandbox_pid 2>/dev/null; then
        log_info "沙盒服务启动成功 (PID: $sandbox_pid)"
    else
        log_error "沙盒服务启动失败！"
        cat /hoj/log/judgeserver/sandbox.log 2>/dev/null || true
        return 1
    fi

    # 等待沙盒服务就绪
    local max_wait=10
    local wait_count=0
    while [ $wait_count -lt $max_wait ]; do
        if curl -s http://localhost:5050/version > /dev/null 2>&1; then
            log_info "沙盒服务已就绪"
            curl -s http://localhost:5050/version
            return 0
        fi
        sleep 1
        wait_count=$((wait_count + 1))
    done

    log_warn "沙盒服务可能未完全就绪，继续启动..."
    return 0
}

# 获取系统总内存（MB）
get_total_memory() {
    local mem_kb=$(grep MemTotal /proc/meminfo 2>/dev/null | awk '{print $2}')
    if [ -z "$mem_kb" ]; then
        mem_kb=$((1024 * 1024))  # 默认 1GB
    fi
    echo $((mem_kb / 1024))
}

# 获取 CPU 核心数
get_cpu_cores() {
    nproc 2>/dev/null || grep -c ^processor /proc/cpuinfo 2>/dev/null || echo 1
}

# 根据内存大小确定服务器类型
detect_server_type() {
    local total_mem=$1

    if [ "$total_mem" -le 2048 ]; then
        echo "micro"
    elif [ "$total_mem" -le 4096 ]; then
        echo "small"
    elif [ "$total_mem" -le 8192 ]; then
        echo "medium"
    elif [ "$total_mem" -le 16384 ]; then
        echo "large"
    else
        echo "xlarge"
    fi
}

# 根据服务器类型生成 JVM 参数
generate_jvm_opts() {
    local server_type=$1

    case "$server_type" in
        "micro")
            echo "-server -Xms128m -Xmx128m -XX:MetaspaceSize=16m -XX:MaxMetaspaceSize=32m -XX:+UseSerialGC -Dfile.encoding=UTF-8 -Duser.timezone=Asia/Shanghai"
            ;;
        "small")
            echo "-server -Xms256m -Xmx256m -XX:MetaspaceSize=32m -XX:MaxMetaspaceSize=64m -XX:+UseG1GC -XX:MaxGCPauseMillis=200 -Dfile.encoding=UTF-8 -Duser.timezone=Asia/Shanghai"
            ;;
        "medium")
            echo "-server -Xms512m -Xmx512m -XX:MetaspaceSize=64m -XX:MaxMetaspaceSize=128m -XX:+UseG1GC -XX:MaxGCPauseMillis=200 -Dfile.encoding=UTF-8 -Duser.timezone=Asia/Shanghai"
            ;;
        "large")
            echo "-server -Xms1024m -Xmx1024m -XX:MetaspaceSize=128m -XX:MaxMetaspaceSize=256m -XX:+UseG1GC -XX:MaxGCPauseMillis=200 -Dfile.encoding=UTF-8 -Duser.timezone=Asia/Shanghai"
            ;;
        "xlarge")
            echo "-server -Xms1536m -Xmx1536m -XX:MetaspaceSize=128m -XX:MaxMetaspaceSize=256m -XX:+UseG1GC -XX:MaxGCPauseMillis=200 -Dfile.encoding=UTF-8 -Duser.timezone=Asia/Shanghai"
            ;;
        *)
            generate_jvm_opts "small"
            ;;
    esac
}

# 根据服务器类型生成判题并发配置
generate_judge_config() {
    local server_type=$1
    local cpu_cores=$2

    case "$server_type" in
        "micro")
            echo "1 1"
            ;;
        "small")
            echo "2 2"
            ;;
        "medium")
            echo "4 4"
            ;;
        "large")
            echo "8 8"
            ;;
        "xlarge")
            echo "$((cpu_cores * 2)) $((cpu_cores * 2))"
            ;;
        *)
            echo "2 2"
            ;;
    esac
}

# 主逻辑
main() {
    log_info "=========================================="
    log_info "HOJ 判题服务启动 - 自动资源检测"
    log_info "=========================================="

    # 启动沙盒服务
    start_sandbox || log_warn "沙盒服务启动失败，判题可能无法正常工作"

    # 检测系统资源
    local total_mem=$(get_total_memory)
    local cpu_cores=$(get_cpu_cores)
    local server_type=$(detect_server_type "$total_mem")

    log_info "检测到服务器配置: ${cpu_cores} 核 CPU, ${total_mem}MB 内存"
    log_info "服务器类型: ${server_type}"

    # 生成 JVM 参数
    local auto_jvm_opts=$(generate_jvm_opts "$server_type")

    # 生成判题并发配置
    local judge_config=$(generate_judge_config "$server_type" "$cpu_cores")
    local max_task=$(echo $judge_config | awk '{print $1}')
    local max_remote_task=$(echo $judge_config | awk '{print $2}')

    # 如果环境变量中已有配置，检查是否需要覆盖
    if [ -n "$JAVA_OPTS" ]; then
        if echo "$JAVA_OPTS" | grep -q "\-Xmx"; then
            log_info "使用环境变量中的 JAVA_OPTS: $JAVA_OPTS"
            FINAL_JAVA_OPTS="$JAVA_OPTS"
        else
            log_info "环境变量 JAVA_OPTS 未设置内存限制，使用自动检测的参数"
            FINAL_JAVA_OPTS="$auto_jvm_opts $JAVA_OPTS"
        fi
    else
        log_info "使用自动检测的 JVM 参数: $auto_jvm_opts"
        FINAL_JAVA_OPTS="$auto_jvm_opts"
    fi

    # 设置判题并发配置（如果环境变量未设置）
    export MAX_TASK_NUM=${MAX_TASK_NUM:-$max_task}
    export REMOTE_JUDGE_MAX_TASK_NUM=${REMOTE_JUDGE_MAX_TASK_NUM:-$max_remote_task}

    log_info "最终 JVM 参数: $FINAL_JAVA_OPTS"
    log_info "判题并发配置: MAX_TASK_NUM=$MAX_TASK_NUM, REMOTE_JUDGE_MAX_TASK_NUM=$REMOTE_JUDGE_MAX_TASK_NUM"
    log_info "=========================================="

    # 启动应用
    exec java $FINAL_JAVA_OPTS -jar /app/app.jar
}

main "$@"
