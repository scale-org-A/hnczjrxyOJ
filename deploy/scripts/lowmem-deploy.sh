#!/bin/bash
# HOJ 低配置服务器优化部署脚本
# 适用于 2GB-4GB 内存的服务器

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

# 检查系统资源
check_resources() {
    local mem_kb=$(grep MemTotal /proc/meminfo 2>/dev/null | awk '{print $2}')
    local mem_mb=$((mem_kb / 1024))
    local available_kb=$(grep MemAvailable /proc/meminfo 2>/dev/null | awk '{print $2}')
    local available_mb=$((available_kb / 1024))

    log_info "系统总内存: ${mem_mb}MB, 可用内存: ${available_mb}MB"

    if [ "$available_mb" -lt 500 ]; then
        log_warn "可用内存不足 500MB，建议先清理内存"
        sync && echo 3 > /proc/sys/vm/drop_caches 2>/dev/null || true
    fi

    return $mem_mb
}

# 清理 Docker 资源
cleanup_docker() {
    log_info "清理 Docker 未使用资源..."
    docker system prune -f --volumes 2>/dev/null || true
    docker image prune -f 2>/dev/null || true
}

# 停止所有容器以释放内存
stop_containers() {
    log_info "停止容器以释放内存..."
    docker stop hoj-frontend hoj-backend hoj-judge 2>/dev/null || true
}

# 启动容器（按顺序，避免同时启动）
start_containers() {
    log_info "按顺序启动容器..."

    # 先启动基础服务
    docker start hoj-mysql hoj-redis hoj-nacos 2>/dev/null || true
    sleep 30

    # 等待基础服务健康
    for i in {1..10}; do
        if docker exec hoj-mysql mysqladmin ping -h localhost --silent 2>/dev/null; then
            log_info "MySQL 已就绪"
            break
        fi
        sleep 5
    done

    # 启动后端
    docker start hoj-backend 2>/dev/null || true
    sleep 30

    # 启动判题服务
    docker start hoj-judge 2>/dev/null || true
    sleep 20

    # 启动前端
    docker start hoj-frontend 2>/dev/null || true
}

# 低内存模式构建前端
build_frontend_lowmem() {
    log_info "使用低内存模式构建前端..."

    # 设置 Node 内存限制
    export NODE_OPTIONS="--max-old-space-size=512"

    # 停止其他容器
    stop_containers

    # 清理 Docker 缓存
    cleanup_docker

    # 构建前端
    cd /opt/hoj

    # 使用多阶段构建，分步执行
    docker build \
        --memory=1g \
        --memory-swap=2g \
        --cpus=1 \
        -f Dockerfile.frontend \
        -t hoj-frontend:latest \
        . 2>&1 | tail -50
}

# 快速更新前端（使用预构建的 dist 目录）
quick_update_frontend() {
    log_info "快速更新前端..."

    cd /opt/hoj

    # 如果 dist 目录已存在，直接使用
    if [ -d "hoj-vue/dist" ]; then
        log_info "使用本地 dist 目录"

        # 创建临时 nginx 容器
        docker run --rm \
            -v $(pwd)/hoj-vue/dist:/usr/share/nginx/html \
            -v $(pwd)/nginx.conf:/etc/nginx/conf.d/default.conf \
            --name hoj-frontend-temp \
            nginx:1.27-alpine &

        sleep 5
        docker commit hoj-frontend-temp hoj-frontend:latest 2>/dev/null || true
        docker stop hoj-frontend-temp 2>/dev/null || true

        log_info "前端镜像已更新"
        return 0
    fi

    # 否则进行低内存构建
    build_frontend_lowmem
}

# 主函数
main() {
    log_info "=========================================="
    log_info "HOJ 低配置服务器优化部署"
    log_info "=========================================="

    # 检查资源
    check_resources

    # 清理
    cleanup_docker

    # 根据参数执行不同操作
    case "$1" in
        "build")
            build_frontend_lowmem
            ;;
        "quick")
            quick_update_frontend
            ;;
        "restart")
            stop_containers
            start_containers
            ;;
        "cleanup")
            cleanup_docker
            ;;
        *)
            log_info "可用命令: build, quick, restart, cleanup"
            log_info "默认执行完整部署流程"
            quick_update_frontend
            start_containers
            ;;
    esac

    log_info "=========================================="
    log_info "部署完成"
    docker ps --format 'table {{.Names}}\t{{.Status}}'
}

main "$@"