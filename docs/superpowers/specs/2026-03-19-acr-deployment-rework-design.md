# HOJ 阿里云 ACR 一键部署重构设计

## 1. 背景

当前仓库中已经存在根目录 `deploy.sh`、`docker-compose.yml`、`DOCKER_DEPLOY.md` 等部署材料，但存在以下问题：

- 部署脚本、Compose 配置、Dockerfile、文档之间不一致。
- 根目录 `docker-compose.yml` 引用了缺失的 `Dockerfile.frontend`，无法稳定一键部署。
- 现有后端与判题镜像构建链路依赖本地 `target/*.jar`，服务器侧无法仅通过拉镜像完成部署。
- 配置中存在公网 IP、访问地址等硬编码，换服务器后需要大量手工修改。
- 部署说明入口分散，用户需要来回查阅多份旧文档。
- 资源参数缺少统一的自动适配策略，低配服务器和高配服务器都容易出现默认值不合适的问题。

本次重构的目标不是继续修补旧部署链路，而是建立一套新的、面向生产可重复执行的部署方案。

## 2. 目标

### 2.1 主要目标

- 以“单机一键部署优先”重新整理部署流程。
- 镜像统一发布到阿里云 ACR 个人版，服务器只负责拉取镜像并启动服务。
- 部署脚本采用“半交互初始化 + 非交互启动”模式。
- 根据服务器 CPU、内存、架构自动生成推荐资源参数。
- 中文文档收敛为单一入口，降低首次部署门槛。
- 设计中保留后续扩展为多判题机部署的能力，但本次不优先实现完整分布式方案。

### 2.2 非目标

- 本次不重构业务代码与业务架构。
- 本次不把服务器从零安装 Docker 的流程纳入核心部署脚本。
- 本次不优先支持“服务器源码编译再部署”作为主路径。
- 本次不把旧根目录部署文件强制兼容到底，允许在 `deploy/` 目录中建立新方案。

## 3. 总体方案

采用“镜像优先部署”方案：

1. 在本地或 CI 中构建三类业务镜像：
   - 前端镜像
   - 后端镜像
   - JudgeServer 镜像
2. 将镜像推送到阿里云 ACR 个人版。
3. 服务器只保留部署目录、`.env` 配置、Compose 模板和脚本。
4. 首次部署先执行初始化脚本，生成 `.env`。
5. 启动时统一执行 `docker compose --env-file ... pull/up`。
6. 启动后由脚本完成健康检查和结果摘要输出。

该方案的核心收益：

- 服务器无需安装 Java、Maven、Node。
- 部署失败面显著收缩，避免服务器环境不一致导致的问题。
- 更新与回滚直接依赖镜像 tag，便于运维。
- 后续增加独立判题机时，只需要新增 JudgeServer 部署模板即可。

## 4. 目标目录结构

新增部署专用目录，隔离旧部署材料：

```text
deploy/
  README.md
  compose/
    docker-compose.yml
    .env.example
  docs/
    01-准备环境.md
    02-单机部署.md
    03-更新与回滚.md
    04-扩展多判题机.md
    05-常见问题.md
  scripts/
    deploy.sh
    build-images.sh
    push-images.sh
    lib/
      common.sh
      env.sh
      docker.sh
      health.sh
      resource.sh
```

说明：

- `deploy/README.md` 作为唯一中文入口。
- `compose/docker-compose.yml` 为新单机部署模板。
- `compose/.env.example` 提供变量说明与默认占位值。
- `scripts/deploy.sh` 提供统一命令入口。
- `build-images.sh`、`push-images.sh` 用于镜像发布，可先支持本地发布，再考虑接入 CI。

## 5. 镜像发布设计

### 5.1 镜像命名

镜像统一发布到阿里云 ACR 个人版，建议命名为：

- `registry.cn-<region>.aliyuncs.com/<namespace>/hoj-frontend:<tag>`
- `registry.cn-<region>.aliyuncs.com/<namespace>/hoj-backend:<tag>`
- `registry.cn-<region>.aliyuncs.com/<namespace>/hoj-judgeserver:<tag>`

### 5.2 Tag 规范

- 开发测试：`dev-<date>-<shortsha>`
- 稳定发布：`vX.Y.Z`
- 可选滚动标签：`latest`

生产部署默认使用稳定版本 tag，不默认依赖 `latest`。

### 5.3 镜像构建要求

- 前端需要补齐 `Dockerfile.frontend`。
- 后端与 JudgeServer 的 Dockerfile 需要从“复制本地 `target/*.jar`”改为更稳定的可发布链路。
- 优先支持多阶段构建，保证镜像构建过程自包含。
- 如果后续使用 CI，应优先支持 `amd64` / `arm64` 多架构镜像，或至少提供按架构区分的 tag。

## 6. 部署交互流程设计

### 6.1 命令设计

部署脚本统一暴露以下命令：

```bash
./deploy/scripts/deploy.sh init
./deploy/scripts/deploy.sh deploy
./deploy/scripts/deploy.sh status
./deploy/scripts/deploy.sh update
```

必要时可后续扩展：

```bash
./deploy/scripts/deploy.sh logs
./deploy/scripts/deploy.sh rollback <tag>
```

### 6.2 `init` 流程

`init` 只负责收集配置并生成部署所需文件，不直接启动服务。

流程如下：

1. 检查 `docker` 与 `docker compose` 是否可用。
2. 探测服务器架构、CPU 核数、内存大小。
3. 半交互收集必要参数：
   - 站点访问地址（域名或公网 IP）
   - 阿里云 ACR 仓库地址、命名空间、镜像 tag
   - MySQL root 密码
   - Redis 密码
   - Nacos 密码
   - 是否启用邮箱配置
   - 是否启用远程判题
4. 自动生成随机安全参数：
   - `JWT_TOKEN_SECRET`
   - `JUDGE_TOKEN`
   - `NACOS_AUTH_TOKEN`
5. 根据资源探测结果自动计算：
   - `BACKEND_JAVA_OPTS`
   - `JUDGESERVER_JAVA_OPTS`
   - `MAX_TASK_NUM`
   - `REMOTE_JUDGE_MAX_TASK_NUM`
   - `PARALLEL_TASK`
6. 生成 `deploy/.env`。
7. 输出关键配置摘要，提醒用户确认。

### 6.3 `deploy` 流程

`deploy` 只负责按现有配置启动服务。

流程如下：

1. 校验 `deploy/.env` 是否存在。
2. 执行 `docker compose --env-file deploy/.env config` 做配置预检查。
3. 按需执行 `docker login` 到阿里云 ACR。
4. 执行 `docker compose --env-file deploy/.env pull`。
5. 执行 `docker compose --env-file deploy/.env up -d`。
6. 依次执行健康检查。
7. 输出访问地址、容器状态、关键服务健康结果。

### 6.4 `status` 流程

统一查看运行状态：

- `docker compose ps`
- 容器健康状态
- 服务接口健康检查
- 服务器 CPU / 内存摘要
- 当前使用的镜像 tag 与资源参数

### 6.5 `update` 流程

更新流程只依赖已有 `.env`：

1. 读取当前 `.env`
2. `docker compose pull`
3. `docker compose up -d`
4. 重新执行健康检查

## 7. 资源自动适配设计

自动适配采用“自动计算 + 可手动覆盖”原则：脚本生成推荐值，用户仍可修改 `.env`。

### 7.1 探测项

- `CPU_CORES`
- `TOTAL_MEM_MB`
- `ARCH`（`amd64` / `arm64`）

### 7.2 Backend JVM 规则

- 小于 3GB：
  - `-Xms256m -Xmx512m`
- 3GB 到 6GB：
  - `-Xms512m -Xmx1024m`
- 6GB 到 12GB：
  - `-Xms1024m -Xmx2048m`
- 大于等于 12GB：
  - `-Xms2048m -Xmx4096m`，或限制为总内存约 25%

Backend JVM 不追求吃满内存，优先为 MySQL、Redis、Judge 运行空间留余量。

### 7.3 JudgeServer JVM 规则

- 小于 3GB：
  - `-Xms256m -Xmx512m`
- 3GB 到 6GB：
  - `-Xms512m -Xmx1024m`
- 6GB 到 12GB：
  - `-Xms1024m -Xmx1536m`
- 大于等于 12GB：
  - `-Xms1024m -Xmx2048m`

JudgeServer 的主要资源消耗来自沙箱与评测进程，JVM 堆保持保守更稳妥。

### 7.4 判题并发规则

脚本默认生成：

- `MAX_TASK_NUM = max(1, CPU_CORES)`
- `REMOTE_JUDGE_MAX_TASK_NUM = max(2, CPU_CORES * 2)`
- `PARALLEL_TASK = max(1, CPU_CORES)`

说明：

- 当前项目内部对 `-1` 也有 CPU 推导逻辑，但部署脚本应显式写入最终值，避免部署层与应用层出现双重默认。
- 单机部署中同机还要运行 MySQL、Redis、Nacos、Backend，不建议默认把并发推到极限。

### 7.5 低配保护

- `1C2G`：允许部署，但提示仅建议测试环境。
- `2C4G`：作为单机推荐起点。
- `4C8G+`：适合中小规模正式使用。

脚本在低配机器上给出警告，但不直接拒绝部署。

## 8. 配置设计

### 8.1 变量分层

配置分为以下几类：

- 仓库与镜像配置
- 基础服务密码配置
- 站点访问配置
- Java 资源配置
- 判题并发配置
- 可选功能配置（邮件、远程判题）

### 8.2 核心变量示例

```env
SITE_HOST=example.com
SITE_PROTOCOL=http

ACR_REGISTRY=registry.cn-shanghai.aliyuncs.com
ACR_NAMESPACE=your-namespace
IMAGE_TAG=v1.0.0

MYSQL_ROOT_PASSWORD=change_me
REDIS_PASSWORD=change_me
NACOS_PASSWORD=change_me

JWT_TOKEN_SECRET=generated_secret
JUDGE_TOKEN=generated_secret
NACOS_AUTH_TOKEN=generated_secret

BACKEND_JAVA_OPTS=-server -Xms512m -Xmx1024m -Dfile.encoding=UTF-8 -Duser.timezone=Asia/Shanghai
JUDGESERVER_JAVA_OPTS=-server -Xms512m -Xmx1024m -Dfile.encoding=UTF-8 -Duser.timezone=Asia/Shanghai

MAX_TASK_NUM=2
REMOTE_JUDGE_MAX_TASK_NUM=4
PARALLEL_TASK=2
```

### 8.3 硬编码治理

本次重构要求去掉旧部署材料中的以下硬编码：

- 固定公网 IP
- 固定镜像来源
- 固定站点访问地址
- 与服务器资源无关的固定 JVM 参数

## 9. 文档重构设计

部署文档统一改为中文，并收敛为单一入口。

### 9.1 文档入口

`deploy/README.md` 只保留最短路径：

1. 准备 Docker 与 Docker Compose
2. 登录阿里云 ACR
3. 执行 `init`
4. 执行 `deploy`
5. 执行 `status`

### 9.2 子文档分工

- `01-准备环境.md`
  - 仅写最低服务器要求、开放端口、Docker 前提
- `02-单机部署.md`
  - 首次部署完整流程
- `03-更新与回滚.md`
  - 如何切换镜像 tag、如何更新、如何回滚
- `04-扩展多判题机.md`
  - 如何在后续增加独立 JudgeServer 节点
- `05-常见问题.md`
  - 常见错误与排查手段

### 9.3 文档要求

- 全部中文
- 避免旧文档中重复、跳转过多、前提不清的问题
- 命令示例统一使用 `docker compose`，不再默认使用旧式 `docker-compose`

## 10. 多判题机扩展预留

虽然本次优先单机部署，但需要保留后续扩展位：

- Compose 变量命名不要绑定单机假设。
- `JUDGE_SERVER_NAME`、`JUDGE_SERVER_IP`、`NACOS` 相关变量保持可复用。
- 文档中单独提供“扩展独立判题机”的说明，不与单机首次部署主流程混写。
- 后续可以新增独立 `judge-node` Compose 模板，只部署 JudgeServer 与必要挂载。

## 11. 风险与边界

### 11.1 已知风险

- 当前仓库尚无稳定的镜像发布流水线，需要补齐本地或 CI 发布链路。
- 若阿里云 ACR 不提供多架构统一 manifest，需要额外处理架构区分 tag。
- 旧根目录部署脚本与文档可能仍被误用，需要在新文档中明确废弃关系。

### 11.2 控制策略

- 先在 `deploy/` 目录实现新方案，不直接覆盖旧部署入口。
- 先跑通单机镜像部署，再补交互脚本与资源适配。
- 保留 `.env` 的人工可编辑能力，避免自动化过度封闭。

## 12. 验收标准

完成本设计对应实施后，应满足以下验收标准：

1. 新用户只阅读一份中文部署文档即可完成单机部署。
2. 服务器不需要安装 Java、Maven、Node。
3. 部署依赖镜像拉取，而不是服务器源码编译。
4. 脚本能够根据 CPU / 内存自动生成推荐资源参数。
5. 更新和回滚可以通过镜像 tag 完成。
6. 部署链路不再依赖固定公网 IP 或其他硬编码服务器参数。

## 13. 建议实施顺序

1. 补齐三类镜像的 Dockerfile 与构建链路。
2. 在新 `deploy/compose` 中先跑通单机 Compose 模板。
3. 实现 `init / deploy / status / update` 脚本。
4. 接入资源自动适配逻辑。
5. 重写中文部署文档。
6. 增补多判题机扩展说明。

