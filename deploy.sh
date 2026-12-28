#!/bin/bash

# HOJ项目云服务器自动部署脚本
# 适用于 Ubuntu 18.04+ / CentOS 7+
# 服务器IP: 49.233.191.26

set -e

# 颜色定义
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m'

print_message() {
    echo -e "${GREEN}[$(date +'%Y-%m-%d %H:%M:%S')]${NC} $1"
}

print_error() {
    echo -e "${RED}[ERROR]${NC} $1"
}

print_warning() {
    echo -e "${YELLOW}[WARNING]${NC} $1"
}

print_info() {
    echo -e "${BLUE}[INFO]${NC} $1"
}

# 显示帮助信息
show_help() {
    echo "HOJ项目部署脚本"
    echo ""
    echo "用法: $0 [选项]"
    echo ""
    echo "选项:"
    echo "  install     安装Docker环境"
    echo "  deploy      完整部署项目"
    echo "  update      更新项目"
    echo "  stop        停止所有服务"
    echo "  restart     重启所有服务"
    echo "  logs        查看服务日志"
    echo "  status      检查服务状态"
    echo "  backup      备份数据"
    echo "  help        显示此帮助信息"
    echo ""
    echo "示例:"
    echo "  $0 deploy   # 完整部署"
    echo "  $0 logs     # 查看日志"
}

# 检查是否为root用户
check_root() {
    if [[ $EUID -ne 0 ]]; then
        print_error "请使用root用户运行此脚本"
        exit 1
    fi
}

# 安装Docker环境
install_docker() {
    print_message "开始安装Docker环境..."

    # 检测系统类型
    if command -v apt-get &> /dev/null; then
        # Ubuntu/Debian系统
        print_info "检测到Ubuntu/Debian系统"
        apt-get update
        apt-get install -y \
            apt-transport-https \
            ca-certificates \
            curl \
            gnupg-agent \
            software-properties-common

        # 添加Docker官方GPG密钥
        curl -fsSL https://download.docker.com/linux/ubuntu/gpg | apt-key add -

        # 设置Docker仓库
        add-apt-repository \
            "deb [arch=amd64] https://download.docker.com/linux/ubuntu \
            $(lsb_release -cs) \
            stable"

        # 安装Docker
        apt-get update
        apt-get install -y docker-ce docker-ce-cli containerd.io

    elif command -v yum &> /dev/null; then
        # CentOS系统
        print_info "检测到CentOS系统"
        yum install -y yum-utils
        yum-config-manager --add-repo https://download.docker.com/linux/centos/docker-ce.repo
        yum install -y docker-ce docker-ce-cli containerd.io
    else
        print_error "不支持的系统类型"
        exit 1
    fi

    # 启动Docker服务
    systemctl start docker
    systemctl enable docker

    # 安装Docker Compose
    curl -L "https://github.com/docker/compose/releases/download/v2.20.0/docker-compose-$(uname -s)-$(uname -m)" -o /usr/local/bin/docker-compose
    chmod +x /usr/local/bin/docker-compose

    print_message "Docker环境安装完成"
    docker --version
    docker-compose --version
}

# 克隆项目
clone_project() {
    print_message "克隆HOJ项目..."

    cd /opt

    # 如果目录已存在，先备份
    if [ -d "hnczjrxy_hoj" ]; then
        print_warning "备份现有项目目录..."
        mv hnczjrxy_hoj hnczjrxy_hoj_backup_$(date +%Y%m%d_%H%M%S)
    fi

    # 克隆项目
    if command -v git &> /dev/null; then
        git clone -b v1.6-20251121-haihangyuan https://gitee.com/hai2072158919/hnczjrxy_hoj.git
    else
        print_error "Git未安装，请先安装Git"
        print_info "Ubuntu/Debian: apt-get install git"
        print_info "CentOS: yum install git"
        exit 1
    fi

    cd hnczjrxy_hoj

    # 验证分支
    current_branch=$(git branch --show-current)
    if [ "$current_branch" != "v1.6-20251121-haihangyuan" ]; then
        print_error "分支切换失败"
        exit 1
    fi

    # 验证部署文件
    if [ ! -f "docker-compose.yml" ]; then
        print_error "部署文件不存在，请检查项目完整性"
        exit 1
    fi

    print_message "项目克隆完成"
}

# 配置环境变量
configure_env() {
    print_message "配置环境变量..."

    if [ ! -f ".env.local" ]; then
        cp .env .env.local
        print_warning "请编辑 .env.local 文件，修改默认密码！"
        print_info "重要配置项："
        echo "  MYSQL_ROOT_PASSWORD=你的MySQL密码"
        echo "  REDIS_PASSWORD=你的Redis密码"
        echo "  JWT_TOKEN_SECRET=32位随机密钥"
        echo "  JUDGE_TOKEN=32位随机密钥"
        echo ""
        print_info "请按任意键继续，或按 Ctrl+C 退出修改配置..."
        read -n 1
    fi

    # 验证必要配置
    if ! grep -q "MYSQL_ROOT_PASSWORD=" .env.local; then
        print_error "环境变量配置不完整"
        exit 1
    fi

    print_message "环境变量配置完成"
}

# 配置防火墙
configure_firewall() {
    print_message "配置防火墙..."

    ports=(80 443 3306 6379 6688 8088 8848)

    if command -v ufw &> /dev/null; then
        # Ubuntu/Debian
        for port in "${ports[@]}"; do
            ufw allow $port/tcp
        done
        print_message "Ubuntu防火墙配置完成"
    elif command -v firewall-cmd &> /dev/null; then
        # CentOS
        for port in "${ports[@]}"; do
            firewall-cmd --permanent --add-port=$port/tcp
        done
        firewall-cmd --reload
        print_message "CentOS防火墙配置完成"
    else
        print_warning "未检测到防火墙管理工具，请手动开放端口: ${ports[*]}"
    fi
}

# 创建必要目录
create_directories() {
    print_message "创建必要目录..."

    mkdir -p /hoj/{data,log,uploads,testcase,judge,backup}
    chmod -R 755 /hoj

    print_message "目录创建完成"
}

# 部署项目
deploy_project() {
    print_message "开始部署HOJ项目..."

    # 停止可能存在的容器
    docker-compose down 2>/dev/null || true

    # 清理Docker缓存
    docker system prune -f

    # 启动服务
    print_message "构建Docker镜像并启动服务..."
    docker-compose --env-file .env.local up -d

    print_message "项目部署完成，正在等待服务启动..."
}

# 等待服务启动
wait_for_services() {
    print_info "等待服务启动..."

    local max_attempts=20
    local attempt=1

    print_info "等待MySQL启动..."
    while [ $attempt -le $max_attempts ]; do
        if docker-compose exec mysql mysqladmin ping -h"localhost" --silent &>/dev/null; then
            print_status "MySQL启动成功"
            break
        fi

        if [ $attempt -eq $max_attempts ]; then
            print_error "MySQL启动超时"
            docker-compose logs mysql
            exit 1
        fi

        sleep 10
        ((attempt++))
    done

    print_info "等待后端服务启动..."
    attempt=1
    while [ $attempt -le $max_attempts ]; do
        if curl -f http://localhost:6688/api/public/health &>/dev/null; then
            print_status "后端服务启动成功"
            break
        fi

        if [ $attempt -eq $max_attempts ]; then
            print_error "后端服务启动超时"
            docker-compose logs hoj-backend
            exit 1
        fi

        sleep 15
        ((attempt++))
    done

    sleep 10
    if curl -f http://localhost:80 &>/dev/null; then
        print_status "前端服务启动成功"
    else
        print_warning "前端服务可能还在启动中"
    fi
}

# 显示部署结果
show_result() {
    print_info "HOJ项目部署完成！"
    echo ""
    print_message "=========================================="
    echo "访问地址："
    echo "=========================================="
    echo "前端系统: http://49.233.191.26"
    echo "后端API: http://49.233.191.26:6688/api"
    echo "Nacos控制台: http://49.233.191.26:8848/nacos"
    echo ""
    print_message "=========================================="
    echo "默认管理员账号："
    echo "=========================================="
    echo "用户名: root"
    echo "密码: hoj123456"
    echo ""
    print_warning "请立即修改默认密码！"
    echo ""
    print_message "=========================================="
    echo "常用命令："
    echo "=========================================="
    echo "查看日志: $0 logs"
    echo "重启服务: $0 restart"
    echo "停止服务: $0 stop"
    echo "检查状态: $0 status"
    echo "备份数据: $0 backup"
    echo ""
    print_message "服务状态："
    docker-compose ps
}

# 查看日志
show_logs() {
    print_info "查看服务日志..."
    docker-compose logs -f
}

# 停止服务
stop_services() {
    print_info "停止HOJ服务..."
    docker-compose down
    print_message "服务已停止"
}

# 重启服务
restart_services() {
    print_info "重启HOJ服务..."
    docker-compose restart
    print_message "服务重启完成"
}

# 检查服务状态
check_status() {
    print_info "检查服务状态..."

    echo "=========================================="
    echo "Docker容器状态："
    echo "=========================================="
    docker-compose ps

    echo ""
    echo "=========================================="
    echo "服务健康检查："
    echo "=========================================="

    if curl -f http://localhost:6688/api/public/health &>/dev/null; then
        print_status "后端服务正常"
    else
        print_error "后端服务异常"
    fi

    if curl -f http://localhost:80 &>/dev/null; then
        print_status "前端服务正常"
    else
        print_error "前端服务异常"
    fi

    echo ""
    echo "=========================================="
    echo "系统资源使用："
    echo "=========================================="
    echo "磁盘使用："
    df -h | grep -E "(Filesystem|/dev/)"
    echo ""
    echo "内存使用："
    free -h
    echo ""
    echo "Docker资源使用："
    docker stats --no-stream
}

# 更新项目
update_project() {
    print_info "更新HOJ项目..."

    cd /opt/hnczjrxy_hoj

    # 拉取最新代码
    git pull origin v1.6-20251121-haihangyuan

    # 重新部署
    docker-compose down
    docker-compose up -d --build

    print_message "项目更新完成"
}

# 备份数据
backup_data() {
    print_info "备份数据..."

    BACKUP_DIR="/hoj/backup/$(date +%Y%m%d_%H%M%S)"
    mkdir -p $BACKUP_DIR

    # 备份MySQL
    if docker-compose exec mysql mysqladmin ping -h"localhost" --silent &>/dev/null; then
        print_info "备份MySQL数据..."
        source .env.local
        docker-compose exec mysql mysqldump -u root -p$MYSQL_ROOT_PASSWORD hoj > $BACKUP_DIR/mysql_backup.sql
        print_status "MySQL备份完成"
    else
        print_warning "MySQL服务未运行，跳过数据库备份"
    fi

    # 备份上传文件
    if [ -d "/hoj/uploads" ]; then
        print_info "备份上传文件..."
        tar -czf $BACKUP_DIR/uploads.tar.gz -C /hoj uploads/ 2>/dev/null || true
        print_status "上传文件备份完成"
    fi

    # 备份测试数据
    if [ -d "/hoj/testcase" ]; then
        print_info "备份测试数据..."
        tar -czf $BACKUP_DIR/testcases.tar.gz -C /hoj testcase/ 2>/dev/null || true
        print_status "测试数据备份完成"
    fi

    print_message "备份完成: $BACKUP_DIR"

    # 清理旧备份（保留最近7天）
    find /hoj/backup -type d -name "????????_??????" -mtime +7 -exec rm -rf {} \; 2>/dev/null || true
}

# 主函数
main() {
    case "${1:-help}" in
        "install")
            check_root
            install_docker
            ;;
        "deploy")
            check_root
            install_docker
            clone_project
            configure_env
            configure_firewall
            create_directories
            deploy_project
            wait_for_services
            show_result
            ;;
        "update")
            check_root
            update_project
            ;;
        "stop")
            check_root
            stop_services
            ;;
        "restart")
            check_root
            restart_services
            ;;
        "logs")
            show_logs
            ;;
        "status")
            check_status
            ;;
        "backup")
            check_root
            backup_data
            ;;
        "help"|*)
            show_help
            ;;
    esac
}

# 错误处理
trap 'print_error "操作过程中发生错误，请检查日志"; exit 1' ERR

# 执行主函数
main "$@"