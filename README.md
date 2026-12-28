# 河南财政金融学院 OJ

![logo](./logo.png)

[![Java](https://img.shields.io/badge/Java-1.8-informational)](http://openjdk.java.net/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-2.2.6.RELEASE-success)](https://spring.io/projects/spring-boot)
[![SpringCloud Alibaba](https://img.shields.io/badge/Spring%20Cloud%20Alibaba-2.2.1.RELEASE-success)](https://spring.io/projects/spring-cloud-alibaba)
[![MySQL](https://img.shields.io/badge/MySQL-8.0-blue)](https://www.mysql.com/)
[![Redis](https://img.shields.io/badge/Redis-7-red)](https://redis.io/)
[![Nacos](https://img.shields.io/badge/Nacos-1.4.2-%23267DF7)](https://github.com/alibaba/nacos)
[![Vue](https://img.shields.io/badge/Vue-2.6-success)](https://cn.vuejs.org/)

简体中文 | [English](./README-EN.md)

基于上游 `HOJ` 定制的在线评测系统。当前仓库的文档和部署方式已经统一到 `deploy/` 目录，不再维护旧的根目录部署链路。

## 项目结构

- `hoj-vue/`：前端项目
- `hoj-springboot/`：后端与 JudgeServer
- `deploy/`：部署脚本、Compose、目标环境配置和部署文档
- `sqlAndsetting/`：数据库初始化 SQL 和配置模板
- `sandbox/`：判题沙盒相关二进制

## 文档入口

- [部署总览](./deploy/README.md)
- [准备环境](./deploy/docs/01-准备环境.md)
- [单机部署](./deploy/docs/02-单机部署.md)
- [自动化部署与 GitHub Secrets](./deploy/docs/03-自动化部署.md)
- [运维与常见问题](./deploy/docs/04-运维与常见问题.md)

## 快速开始

1. 在本地或 CI 构建并推送镜像：

```bash
bash deploy/scripts/build-images.sh --registry ghcr.io --namespace <你的命名空间> --tag <标签> --push
```

2. 在服务器初始化并首次部署：

```bash
bash deploy/scripts/deploy.sh init
bash deploy/scripts/deploy.sh deploy
```

3. 后续更新：

```bash
bash deploy/scripts/deploy.sh update
```

## 自动化部署

仓库已内置：

- 工作流：[.github/workflows/deploy.yml](./.github/workflows/deploy.yml)
- 目标配置：[deploy/targets/prod.env](./deploy/targets/prod.env)

仓库 Secrets 需要配置：

- `DEPLOY_SSH_PRIVATE_KEY`
- `REGISTRY_USERNAME`
- `REGISTRY_PASSWORD`

具体配置步骤见 [deploy/docs/03-自动化部署.md](./deploy/docs/03-自动化部署.md)。

## 本地开发

### 架构说明

```
┌─────────────────────────────────────────────────────────────┐
│                      云服务器 (49.233.191.26)                 │
│  ┌─────────┐  ┌───────┐  ┌────────┐  ┌──────────────────┐   │
│  │  MySQL  │  │ Redis │  │ Nacos  │  │   JudgeServer    │   │
│  │  :3306  │  │ :6379 │  │ :8848  │  │      :8088       │   │
│  └─────────┘  └───────┘  └────────┘  └──────────────────┘   │
└─────────────────────────────────────────────────────────────┘
                              ▲
                              │ 网络连接
                              ▼
┌─────────────────────────────────────────────────────────────┐
│                         本地开发机                           │
│  ┌─────────────────┐          ┌─────────────────────────┐   │
│  │   后端 (Java)    │          │      前端 (Vue)         │   │
│  │     :6688       │◄─────────│        :8066            │   │
│  └─────────────────┘          └─────────────────────────┘   │
└─────────────────────────────────────────────────────────────┘
```

### 云服务器部署基础设施

```bash
# 只启动 MySQL、Redis、Nacos、判题机
docker-compose -f docker-compose.infra.yml up -d

# 检查服务状态
docker-compose -f docker-compose.infra.yml ps
```

### 本地启动

**前端：**

```bash
cd hoj-vue
npm install
npm run serve
```

访问 http://localhost:8066

**后端：**

```bash
cd hoj-springboot

# 方式1: 使用 Maven
mvn -pl DataBackup spring-boot:run -Dspring-boot.run.profiles=local

# 方式2: 在 IDE 中运行
# 设置 Active Profiles: local
# 运行 DataBackup 主类
```

### 端口说明

| 服务 | 云服务器端口 | 本地端口 | 说明 |
|------|-------------|---------|------|
| MySQL | 3306 | - | 数据库 |
| Redis | 6379 | - | 缓存 |
| Nacos | 8848 | - | 服务注册 |
| JudgeServer | 8088 | - | 判题服务 |
| Backend | - | 6688 | 后端 API |
| Frontend | - | 8066 | 前端页面 |

### 注意事项

1. **云服务器防火墙**：确保开放 3306、6379、8848、8088 端口
2. **密码安全**：生产环境请修改 `.env` 中的默认密码
3. **判题服务**：判题机需要在云服务器运行，因为需要沙箱环境

## 说明

- 推荐系统：`Ubuntu 20.04+`
- 推荐配置：`2C4G` 起步
- 如果服务器用户不能直接执行 `docker`，自动化部署可配合 `DOCKER_USE_SUDO=true`
- 正式环境请务必修改数据库、Redis、Nacos、JWT 等密钥
