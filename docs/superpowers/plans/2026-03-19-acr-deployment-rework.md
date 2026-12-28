# HOJ 阿里云 ACR 一键部署重构 Implementation Plan

> **For agentic workers:** REQUIRED: Use superpowers:subagent-driven-development (if subagents available) or superpowers:executing-plans to implement this plan. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 为 HOJ 建立一套基于阿里云 ACR 的单机优先部署方案，服务器仅拉取镜像启动服务，并通过半交互脚本自动生成部署配置与资源参数。

**Architecture:** 新方案集中放在 `deploy/` 目录，隔离现有根目录部署材料。镜像构建链路补齐前端、后端、判题服务三个业务镜像，部署侧通过 `docker compose --env-file` 驱动初始化、启动、更新与健康检查。资源参数由脚本探测 CPU、内存、架构后显式写入 `.env`，避免部署层与应用层双重默认值冲突。

**Tech Stack:** Bash、Docker Compose v2、Nginx、Vue CLI、Maven、Spring Boot、阿里云 ACR

---

## 文件结构映射

**Create:**

- `deploy/README.md`
- `deploy/compose/docker-compose.yml`
- `deploy/compose/.env.example`
- `deploy/docs/01-准备环境.md`
- `deploy/docs/02-单机部署.md`
- `deploy/docs/03-更新与回滚.md`
- `deploy/docs/04-扩展多判题机.md`
- `deploy/docs/05-常见问题.md`
- `deploy/scripts/deploy.sh`
- `deploy/scripts/build-images.sh`
- `deploy/scripts/push-images.sh`
- `deploy/scripts/lib/common.sh`
- `deploy/scripts/lib/env.sh`
- `deploy/scripts/lib/docker.sh`
- `deploy/scripts/lib/health.sh`
- `deploy/scripts/lib/resource.sh`
- `Dockerfile.frontend`

**Modify:**

- `Dockerfile.backend`
- `Dockerfile.judgeserver`
- `README.md`
- `DOCKER_DEPLOY.md`

**Keep unchanged unless implementation forces adjustment:**

- 根目录 `deploy.sh`
- 根目录 `docker-compose.yml`
- 根目录 `.env` / `.env.local`
- `nginx.conf`

**Verification targets:**

- `docker compose -f deploy/compose/docker-compose.yml --env-file deploy/compose/.env.example config`
- `bash deploy/scripts/deploy.sh help`
- `bash deploy/scripts/build-images.sh --help`
- `bash deploy/scripts/push-images.sh --help`

## Chunk 1: 镜像构建链路收敛

### Task 1: 补齐前端 Dockerfile

**Files:**

- Create: `Dockerfile.frontend`
- Read: `hoj-vue/package.json`
- Read: `nginx.conf`

- [ ] **Step 1: 确认前端构建命令与产物目录**

Run:

```bash
cat hoj-vue/package.json
```

Expected: 存在 `npm run build`，且默认产物目录为 `dist/`。

- [ ] **Step 2: 编写前端多阶段构建 Dockerfile**

Implementation notes:

- Stage 1 使用 Node 镜像安装依赖并执行 `npm run build`
- Stage 2 使用 Nginx 镜像复制 `dist/`
- 复制现有 `nginx.conf`
- 暴露 `80`

- [ ] **Step 3: 静态校验 Dockerfile 内容**

Run:

```bash
sed -n '1,220p' Dockerfile.frontend
```

Expected: 含 Node 构建阶段、Nginx 运行阶段、`COPY --from=... /app/dist` 和 `COPY nginx.conf`。

### Task 2: 重构后端 Dockerfile 为自包含多阶段构建

**Files:**

- Modify: `Dockerfile.backend`
- Read: `hoj-springboot/DataBackup/pom.xml`
- Read: `hoj-springboot/pom.xml`

- [ ] **Step 1: 确认后端模块产物名**

Run:

```bash
rg -n "<artifactId>|<finalName>" hoj-springboot/DataBackup/pom.xml
```

Expected: 确认后端模块产物为 `hoj-backend-<version>.jar`。

- [ ] **Step 2: 将 Dockerfile.backend 改为多阶段构建**

Implementation notes:

- 构建阶段使用 Maven + JDK 8 镜像
- 构建时至少包含 `hoj-springboot/api` 与 `hoj-springboot/DataBackup`
- 运行阶段使用 JRE 8 轻量镜像
- `JAVA_OPTS` 改由环境变量注入，不硬编码固定堆参数

- [ ] **Step 3: 静态校验 Dockerfile.backend**

Run:

```bash
sed -n '1,260p' Dockerfile.backend
```

Expected: 不再直接复制本地 `target/*.jar`，而是从构建阶段复制产物。

### Task 3: 重构 JudgeServer Dockerfile 为自包含多阶段构建

**Files:**

- Modify: `Dockerfile.judgeserver`
- Read: `hoj-springboot/JudgeServer/pom.xml`

- [ ] **Step 1: 确认 JudgeServer 模块产物名**

Run:

```bash
rg -n "<artifactId>|<finalName>" hoj-springboot/JudgeServer/pom.xml
```

Expected: 确认 JudgeServer 产物为 `hoj-judgeServer-<version>.jar`。

- [ ] **Step 2: 将 Dockerfile.judgeserver 改为多阶段构建**

Implementation notes:

- 构建阶段使用 Maven + JDK 8
- 运行阶段使用 JRE 8
- 保留当前运行目录、沙箱依赖与健康检查
- `JAVA_OPTS` 改由环境变量注入

- [ ] **Step 3: 静态校验 Dockerfile.judgeserver**

Run:

```bash
sed -n '1,320p' Dockerfile.judgeserver
```

Expected: 不再依赖仓库本地 `target/`，可由 CI 或本地统一构建镜像。

## Chunk 2: 新部署模板与镜像发布脚本

### Task 4: 创建新的 Compose 模板

**Files:**

- Create: `deploy/compose/docker-compose.yml`
- Create: `deploy/compose/.env.example`
- Read: `docker-compose.yml`
- Read: `hoj-springboot/DataBackup/src/main/resources/application-prod.yml`
- Read: `hoj-springboot/JudgeServer/src/main/resources/bootstrap.yml`

- [ ] **Step 1: 从现有 Compose 中提取保留字段**

Run:

```bash
sed -n '1,260p' docker-compose.yml
```

Expected: 明确服务列表为 `mysql`、`redis`、`nacos`、`hoj-backend`、`hoj-frontend`、`hoj-judge-server`。

- [ ] **Step 2: 在新 Compose 中切换为镜像拉取模式**

Implementation notes:

- 业务服务改为 `image:`，不再使用 `build:`
- 镜像地址由 `ACR_REGISTRY`、`ACR_NAMESPACE`、`IMAGE_TAG` 组合
- 环境变量全部来自 `deploy/.env`
- 移除固定公网 IP

- [ ] **Step 3: 创建 `.env.example` 并分组注释变量**

Implementation notes:

- 至少包含站点地址、镜像仓库、密码、安全参数、Java 参数、判题参数
- 注明哪些变量由脚本自动生成
- 注明哪些变量支持手工覆盖

- [ ] **Step 4: 校验 Compose 模板是否可解析**

Run:

```bash
docker compose -f deploy/compose/docker-compose.yml --env-file deploy/compose/.env.example config
```

Expected: 配置解析成功，无未定义变量错误。

### Task 5: 编写镜像构建脚本

**Files:**

- Create: `deploy/scripts/build-images.sh`
- Read: `Dockerfile.frontend`
- Read: `Dockerfile.backend`
- Read: `Dockerfile.judgeserver`

- [ ] **Step 1: 设计脚本参数**

Implementation notes:

- 支持 `--registry`
- 支持 `--namespace`
- 支持 `--tag`
- 支持 `--platform`
- 支持 `--push` 可选开关

- [ ] **Step 2: 实现镜像构建命令**

Implementation notes:

- 明确构建三个镜像
- 默认本地 `docker build`
- 如检测到 `buildx` 再支持 `--platform`

- [ ] **Step 3: 为脚本补充帮助输出**

Run:

```bash
bash deploy/scripts/build-images.sh --help
```

Expected: 输出中文参数说明，不执行实际构建。

### Task 6: 编写镜像推送脚本

**Files:**

- Create: `deploy/scripts/push-images.sh`
- Read: `deploy/scripts/build-images.sh`

- [ ] **Step 1: 设计推送脚本参数**

Implementation notes:

- 与构建脚本保持一致的 `registry`、`namespace`、`tag`
- 可选择只推送部分镜像，默认推送全部

- [ ] **Step 2: 实现推送前校验**

Implementation notes:

- 检查镜像是否已存在于本地
- 检查 `docker login` 状态或在失败时输出明确提示

- [ ] **Step 3: 为脚本补充帮助输出**

Run:

```bash
bash deploy/scripts/push-images.sh --help
```

Expected: 输出中文帮助，不进行实际推送。

## Chunk 3: 部署脚本主流程

### Task 7: 搭建脚本公共库

**Files:**

- Create: `deploy/scripts/lib/common.sh`
- Create: `deploy/scripts/lib/resource.sh`
- Create: `deploy/scripts/lib/env.sh`
- Create: `deploy/scripts/lib/docker.sh`
- Create: `deploy/scripts/lib/health.sh`

- [ ] **Step 1: 在 common 库中实现日志与基础校验**

Implementation notes:

- 彩色日志输出
- 命令存在性检查
- 路径定位
- `.env` 文件存在性检查

- [ ] **Step 2: 在 resource 库中实现资源探测与计算**

Implementation notes:

- 读取 CPU 核数
- 读取总内存
- 识别 `amd64` / `arm64`
- 计算 Backend / Judge JVM 推荐值
- 计算 `MAX_TASK_NUM`、`REMOTE_JUDGE_MAX_TASK_NUM`、`PARALLEL_TASK`

- [ ] **Step 3: 在 env 库中实现半交互变量收集**

Implementation notes:

- 输入站点地址
- 输入 ACR 信息
- 输入 MySQL / Redis / Nacos 密码
- 是否启用邮箱配置
- 是否启用远程判题
- 自动生成随机 token

- [ ] **Step 4: 在 docker 库中封装 compose 命令**

Implementation notes:

- 统一 compose 文件路径
- 统一 `.env` 路径
- 封装 `config`、`pull`、`up`、`ps`、`logs`

- [ ] **Step 5: 在 health 库中实现服务健康检查**

Implementation notes:

- 检查 MySQL
- 检查 Redis
- 检查 Nacos
- 检查 Backend `/api/public/health`
- 检查 Frontend `/`
- 检查 JudgeServer `/judge/health`

### Task 8: 实现部署脚本统一入口

**Files:**

- Create: `deploy/scripts/deploy.sh`
- Read: `deploy/scripts/lib/common.sh`
- Read: `deploy/scripts/lib/resource.sh`
- Read: `deploy/scripts/lib/env.sh`
- Read: `deploy/scripts/lib/docker.sh`
- Read: `deploy/scripts/lib/health.sh`

- [ ] **Step 1: 定义命令入口与帮助信息**

Implementation notes:

- 至少支持 `init`、`deploy`、`status`、`update`
- 帮助信息使用中文

- [ ] **Step 2: 实现 `init`**

Implementation notes:

- 校验 Docker 环境
- 调用资源探测
- 调用半交互输入
- 生成 `deploy/.env`
- 打印关键摘要

- [ ] **Step 3: 实现 `deploy`**

Implementation notes:

- 校验 `deploy/.env`
- 执行 `docker compose config`
- 执行 `pull`
- 执行 `up -d`
- 执行健康检查

- [ ] **Step 4: 实现 `status`**

Implementation notes:

- 输出 `docker compose ps`
- 输出健康状态摘要
- 输出 CPU / 内存与关键资源参数

- [ ] **Step 5: 实现 `update`**

Implementation notes:

- 使用已有 `.env`
- 执行 `pull`
- 执行 `up -d`
- 再次执行健康检查

- [ ] **Step 6: 静态验证脚本帮助输出**

Run:

```bash
bash deploy/scripts/deploy.sh help
```

Expected: 输出中文帮助，不报语法错误。

## Chunk 4: 中文文档与入口收敛

### Task 9: 编写新的中文部署文档

**Files:**

- Create: `deploy/README.md`
- Create: `deploy/docs/01-准备环境.md`
- Create: `deploy/docs/02-单机部署.md`
- Create: `deploy/docs/03-更新与回滚.md`
- Create: `deploy/docs/04-扩展多判题机.md`
- Create: `deploy/docs/05-常见问题.md`

- [ ] **Step 1: 编写唯一入口文档**

Implementation notes:

- `deploy/README.md` 仅保留最短路径
- 说明先 `init` 再 `deploy`
- 说明镜像来自阿里云 ACR

- [ ] **Step 2: 编写准备环境文档**

Implementation notes:

- 写明最低服务器要求
- 写明 Docker / Docker Compose 前提
- 写明需要开放的端口

- [ ] **Step 3: 编写单机部署文档**

Implementation notes:

- 解释初始化问答项
- 解释 `.env` 的生成与修改
- 解释首次部署后的访问方式

- [ ] **Step 4: 编写更新、回滚和扩展文档**

Implementation notes:

- 更新通过切换 tag 或直接拉取新 tag
- 回滚通过回退到旧 tag
- 多判题机文档只描述扩展路径，不与单机主流程混写

- [ ] **Step 5: 编写 FAQ**

Implementation notes:

- 镜像拉取失败
- 容器健康检查失败
- 端口冲突
- 低配机器内存不足
- ACR 登录失败

### Task 10: 更新仓库现有中文入口

**Files:**

- Modify: `README.md`
- Modify: `DOCKER_DEPLOY.md`

- [ ] **Step 1: 更新 README 中的部署说明**

Implementation notes:

- 将部署入口指向新的 `deploy/README.md`
- 明确旧根目录部署材料不再是推荐方案

- [ ] **Step 2: 将 DOCKER_DEPLOY.md 改为迁移说明**

Implementation notes:

- 简要说明旧文档已被新的 `deploy/README.md` 取代
- 避免继续维护两套完整中文部署主文档

## Chunk 5: 集成验证

### Task 11: 验证 Compose 与脚本静态正确性

**Files:**

- Verify: `deploy/compose/docker-compose.yml`
- Verify: `deploy/compose/.env.example`
- Verify: `deploy/scripts/deploy.sh`
- Verify: `deploy/scripts/build-images.sh`
- Verify: `deploy/scripts/push-images.sh`

- [ ] **Step 1: 验证 Compose 变量解析**

Run:

```bash
docker compose -f deploy/compose/docker-compose.yml --env-file deploy/compose/.env.example config >/tmp/hoj-deploy-config.out
```

Expected: 命令退出码为 0。

- [ ] **Step 2: 验证部署脚本帮助输出**

Run:

```bash
bash deploy/scripts/deploy.sh help
```

Expected: 命令退出码为 0，输出 `init`、`deploy`、`status`、`update`。

- [ ] **Step 3: 验证镜像脚本帮助输出**

Run:

```bash
bash deploy/scripts/build-images.sh --help
bash deploy/scripts/push-images.sh --help
```

Expected: 两个命令均退出码为 0。

- [ ] **Step 4: 验证文档入口与路径一致**

Run:

```bash
rg -n "deploy/README.md|deploy/scripts/deploy.sh|docker compose" README.md DOCKER_DEPLOY.md deploy/README.md deploy/docs
```

Expected: 文档统一引用新的部署入口，且示例命令采用 `docker compose`。

### Task 12: 可选的本地烟雾验证

**Files:**

- Verify: `Dockerfile.frontend`
- Verify: `Dockerfile.backend`
- Verify: `Dockerfile.judgeserver`

- [ ] **Step 1: 构建前端镜像进行语法验证**

Run:

```bash
docker build -f Dockerfile.frontend -t hoj-frontend:test .
```

Expected: 镜像构建成功。

- [ ] **Step 2: 构建后端镜像进行语法验证**

Run:

```bash
docker build -f Dockerfile.backend -t hoj-backend:test .
```

Expected: 镜像构建成功；若受网络或 JDK 兼容性影响失败，需记录具体阻塞原因。

- [ ] **Step 3: 构建 JudgeServer 镜像进行语法验证**

Run:

```bash
docker build -f Dockerfile.judgeserver -t hoj-judgeserver:test .
```

Expected: 镜像构建成功；若受网络或依赖问题影响失败，需记录具体阻塞原因。

## 执行注意事项

- 不要覆盖用户已有的根目录 `.env.local`、`deploy.sh` 或其他本地部署试验文件。
- 新实现优先落在 `deploy/` 目录，旧部署入口仅做迁移提示，不做大规模兼容改造。
- 资源自适配逻辑必须允许用户手工覆盖，不能把部署方案做成不可修改的黑盒。
- 文档全部使用中文，示例命令统一使用 `docker compose`。
- 若实现过程中发现多阶段构建在当前依赖或网络条件下成本过高，可降级为“本地统一构建 jar + 镜像打包”的发布链路，但必须保持“服务器仅拉镜像”这一目标不变。

Plan complete and saved to `docs/superpowers/plans/2026-03-19-acr-deployment-rework.md`. Ready to execute?

