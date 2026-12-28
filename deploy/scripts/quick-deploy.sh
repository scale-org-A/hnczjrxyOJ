#!/bin/bash
# HOJ 服务器端快速部署脚本
# 使用预构建的镜像，避免在服务器上构建

set -e

GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m'

log_info() {
    echo -e "${GREEN}[INFO]${NC} $1"
}

log_warn() {
    echo -e "${YELLOW}[WARN]${NC} $1"
}

# 配置
REGISTRY="${REGISTRY:-ghcr.io}"
IMAGE_OWNER="${IMAGE_OWNER:-haihangyuan}"
COMPOSE_FILE="/opt/hoj/deploy/compose/docker-compose.yml"

# 拉取最新镜像
pull_images() {
    log_info "拉取最新镜像..."

    docker pull $REGISTRY/$IMAGE_OWNER/hoj-frontend:latest || log_warn "前端镜像拉取失败，使用本地镜像"
    docker pull $REGISTRY/$IMAGE_OWNER/hoj-backend:latest || log_warn "后端镜像拉取失败，使用本地镜像"
    docker pull $REGISTRY/$IMAGE_OWNER/hoj-judgeserver:latest || log_warn "判题服务镜像拉取失败，使用本地镜像"
}

# 停止服务
stop_services() {
    log_info "停止服务..."
    docker stop hoj-frontend hoj-backend hoj-judge 2>/dev/null || true
}

# 启动服务（按顺序）
start_services() {
    log_info "启动服务..."

    # 基础服务应该已经在运行
    docker start hoj-mysql hoj-redis hoj-nacos 2>/dev/null || true

    # 等待基础服务就绪
    log_info "等待基础服务就绪..."
    sleep 20

    # 启动后端
    docker start hoj-backend 2>/dev/null || true
    log_info "等待后端启动..."
    sleep 30

    # 启动判题服务
    docker start hoj-judge 2>/dev/null || true
    log_info "等待判题服务启动..."
    sleep 20

    # 启动前端
    docker start hoj-frontend 2>/dev/null || true
}

# 更新单个服务
update_service() {
    local service=$1
    log_info "更新 $service..."

    docker stop hoj-$service 2>/dev/null || true
    docker rm hoj-$service 2>/dev/null || true

    # 使用 docker-compose 重新创建
    cd /opt/hoj
    docker-compose -f $COMPOSE_FILE up -d hoj-$service
}

# 显示状态
show_status() {
    log_info "服务状态:"
    docker ps --format 'table {{.Names}}\t{{.Status}}\t{{.Ports}}'
}

# 清理资源
cleanup() {
    log_info "清理未使用的资源..."
    docker system prune -f 2>/dev/null || true
}

# 主函数
main() {
    log_info "=========================================="
    log_info "HOJ 快速部署脚本"
    log_info "=========================================="

    case "$1" in
        "pull")
            pull_images
            ;;
        "update")
            pull_images
            stop_services
            start_services
            ;;
        "update-frontend")
            pull_images
            update_service frontend
            ;;
        "update-backend")
            pull_images
            update_service backend
            ;;
        "update-judge")
            pull_images
            update_service judge
            ;;
        "restart")
            stop_services
            start_services
            ;;
        "cleanup")
            cleanup
            ;;
        *)
            log_info "用法: $0 {pull|update|update-frontend|update-backend|update-judge|restart|cleanup}"
            log_info ""
            log_info "命令说明:"
            log_info "  pull           - 仅拉取最新镜像"
            log_info "  update         - 拉取镜像并更新所有服务"
            log_info "  update-frontend - 仅更新前端"
            log_info "  update-backend  - 仅更新后端"
            log_info "  update-judge    - 仅更新判题服务"
            log_info "  restart        - 重启所有服务"
            log_info "  cleanup        - 清理未使用的资源"
            ;;
    esac

    show_status
}

main "$@"