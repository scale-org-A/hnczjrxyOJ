# HOJ 项目部署 Skill

## 概述
此 skill 用于将 HOJ 项目部署到生产服务器。基于实际部署经验总结，确保部署成功。

## 服务器信息
- **服务器 IP**: 49.233.191.26
- **用户**: ubuntu
- **密码**: Rjxy_403@
- **部署路径**: /opt/hoj
- **服务器配置**: 2核 CPU, ~3.4GB 内存

## 访问地址

| 服务 | 地址 |
|------|------|
| 前端系统 | http://49.233.191.26 |
| 后端API | http://49.233.191.26:6688/api |
| Nacos控制台 | http://49.233.191.26:8848/nacos |
| 判题服务 | http://49.233.191.26:8088 |

## 管理员账号
- **用户名**: root
- **密码**: hoj123456
- **学号/工号**: root

---

## 环境变量配置 (.env)

```bash
# 数据库配置
MYSQL_ROOT_PASSWORD=Rjxy_403@
MYSQL_PASSWORD=hoj123456

# Redis配置（无密码）
REDIS_PASSWORD=

# Nacos配置
NACOS_PASSWORD=nacos
NACOS_AUTH_TOKEN=SecretKey012345678901234567890123456789012345678901234567890123456789
NACOS_AUTH_IDENTITY_KEY=serverIdentity
NACOS_AUTH_IDENTITY_VALUE=security

# JWT和判题Token配置
JWT_TOKEN_SECRET=YourSecretKey123456789012345678901234567890
JUDGE_TOKEN=JudgeToken123456789012345678901234567890

# AI服务配置
AI_API_URL=https://maas-coding-api.cn-huabei-1.xf-yun.com/v2/chat/completions
AI_API_KEY=6f8d6f9b624f4fd9cc8fa6021752a578:MzZmZjE3MWRmMDYxOTliOGIyYjg1Y2Iw
AI_API_MODEL=astron-code-latest
```

---

## Nacos 配置（关键）

### 必需的配置文件

后端需要以下 Nacos 配置文件：

1. **hoj-prod.yml** - 生产环境主配置
2. **hoj-dev.yml** - 开发环境配置（JudgeServer 使用）
3. **hoj-switch.yml** - 开关配置
4. **hoj-web.yml** - 网站配置

### hoj-prod.yml

```yaml
hoj:
  jwt:
    secret: YourSecretKey123456789012345678901234567890
    expire: 86400
    checkRefreshExpire: 43200
    header: token
  judge:
    token: JudgeToken123456789012345678901234567890
  db:
    host: mysql
    port: 3306
    public-host: 49.233.191.26
    public-port: 3306
    name: hoj
    username: root
    password: Rjxy_403@
  redis:
    host: redis
    port: 6379
    password:
```

### hoj-dev.yml

```yaml
hoj:
  jwt:
    secret: hoj-secret-init
    expire: 86400
    checkRefreshExpire: 43200
    header: token
  judge:
    token: hoj-judge-token-init
  db:
    host: mysql
    public-host: 49.233.191.26
    port: 3306
    name: hoj
    username: root
    password: Rjxy_403@
  redis:
    host: redis
    port: 6379
    password:
```

### hoj-switch.yml

```yaml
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
hduUsernameList: []
hduPasswordList: []
cfUsernameList: []
cfPasswordList: []
pojUsernameList: []
pojPasswordList: []
atcoderUsernameList: []
atcoderPasswordList: []
spojUsernameList: []
spojPasswordList: []
libreojUsernameList: []
libreojPasswordList: []
```

### hoj-web.yml

```yaml
emailUsername: admin@example.com
emailPassword: placeholder_password
emailHost: smtp.qq.com
emailPort: 465
emailSsl: true
emailBGImg: https://cdn.jsdelivr.net/gh/HimitZH/CDN/images/HCODE.png
baseUrl: http://49.233.191.26
name: HNCZJRXY OJ
shortName: HNCZJRXY OJ
description: HNCZJRXY Online Judge
register: true
recordName: "© 2020-2024"
recordUrl: "#"
projectName: HNCZJRXY OJ
projectUrl: https://www.hafu.edu.cn
```

---

## 关键配置修改

### 1. bootstrap.yml 修改（必须）

**问题**: 原配置使用外部 IP，容器内无法连接 Nacos

**DataBackup/src/main/resources/bootstrap.yml**:
```yaml
# 原配置（错误）
nacos-url: ${NACOS_URL:49.233.191.26:8848}

# 新配置（正确）- 使用容器网络
nacos-url: ${NACOS_HOST:nacos}:${NACOS_PORT:8848}
```

**JudgeServer/src/main/resources/bootstrap.yml**:
```yaml
# 原配置（错误）
nacos-url: ${NACOS_URL:49.233.191.26:8848}

# 新配置（正确）
nacos-url: ${NACOS_HOST:nacos}:${NACOS_PORT:8848}
```

### 2. Dockerfile.frontend 内存配置

```dockerfile
# 原配置（可能内存不足）
ENV NODE_OPTIONS="--max-old-space-size=512 --openssl-legacy-provider"

# 新配置（避免构建失败）
ENV NODE_OPTIONS="--max-old-space-size=1024 --openssl-legacy-provider"
```

### 3. ShiroConfig.java 默认值修复

```java
// 原配置（会抛出 NumberFormatException）
@Value("${hoj.jwt.expire:7200000L}")
private long expire;

// 新配置（正确）
@Value("${hoj.jwt.expire:7200000}")
private long expire;
```

### 4. Judge Server 使用容器名称

Docker容器重启后IP会变化，使用容器名称避免连接问题：

```bash
# 修改 .env 文件
sed -i 's/JUDGE_SERVER_IP=.*/JUDGE_SERVER_IP=hoj-judge/' /opt/hoj/.env

# 重新创建容器
sudo docker-compose stop hoj-judge-server
sudo docker-compose rm -f hoj-judge-server
sudo docker-compose up -d hoj-judge-server
```

---

## 快速部署流程

### 本地构建 + 上传部署（推荐，避免服务器负载过高）

```bash
# 1. 本地构建 JudgeServer
cd /mnt/c/Users/20721/Desktop/毕业论文/海航源/hnczjrxy_hoj/hoj-springboot
mvn clean package -DskipTests -pl JudgeServer -am

# 2. 上传 JAR 到服务器
sshpass -p "Rjxy_403@" scp hoj-springboot/JudgeServer/target/hoj-judgeServer-4.6.jar ubuntu@49.233.191.26:/tmp/

# 3. 复制到容器并重启
sshpass -p "Rjxy_403@" ssh ubuntu@49.233.191.26 << 'EOF'
sudo docker cp /tmp/hoj-judgeServer-4.6.jar hoj-judge:/app/app.jar
sudo docker restart hoj-judge
sleep 30
sudo docker ps --format "table {{.Names}}\t{{.Status}}" | grep judge
EOF
```

### 本地构建 Backend

```bash
# 1. 本地构建 Backend
cd /mnt/c/Users/20721/Desktop/毕业论文/海航源/hnczjrxy_hoj/hoj-springboot
mvn clean package -DskipTests -pl DataBackup -am

# 2. 上传 JAR 到服务器
sshpass -p "Rjxy_403@" scp hoj-springboot/DataBackup/target/hoj-backend-4.6.jar ubuntu@49.233.191.26:/tmp/

# 3. 复制到容器并重启
sshpass -p "Rjxy_403@" ssh ubuntu@49.233.191.26 << 'EOF'
sudo docker cp /tmp/hoj-backend-4.6.jar hoj-backend:/app/app.jar
sudo docker restart hoj-backend
sleep 30
sudo docker ps --format "table {{.Names}}\t{{.Status}}" | grep backend
EOF
```

### Docker Compose 完整部署

```bash
sshpass -p "Rjxy_403@" ssh ubuntu@49.233.191.26 << 'EOF'
cd /opt/hoj

# 停止所有容器
sudo docker-compose down

# 重新构建（如有代码更新）
sudo docker-compose build --no-cache

# 启动服务
sudo docker-compose up -d

# 等待服务启动
sleep 90

# 检查状态
sudo docker ps --format "table {{.Names}}\t{{.Status}}"
EOF
```

---

## 更新 Nacos 配置

### 通过 Nacos API 更新

```bash
# 登录获取 token
TOKEN=$(curl -s -X POST "http://49.233.191.26:8848/nacos/v1/auth/login" \
  -d "username=root&password=nacos" | jq -r '.accessToken')

# 更新配置
curl -s -X POST "http://49.233.191.26:8848/nacos/v1/cs/configs" \
  -H "accessToken: $TOKEN" \
  -d "dataId=hoj-prod.yml&group=DEFAULT_GROUP&content=<配置内容>"
```

### 通过 MySQL 更新

```bash
sshpass -p "Rjxy_403@" ssh ubuntu@49.233.191.26 << 'EOF'
sudo docker exec -i hoj-mysql mysql -u root -p'Rjxy_403@' nacos << 'SQL'
UPDATE config_info 
SET content = '<完整配置内容>',
    gmt_modified = NOW()
WHERE data_id = 'hoj-prod.yml';
SQL

# 重启服务使配置生效
sudo docker restart hoj-backend hoj-judge-server
EOF
```

---

## 数据库备份与恢复

### 备份文件位置
- `/opt/hoj/hoj_2026.sql` - 包含 188 用户，452 题目

### 导入备份

```bash
sshpass -p "Rjxy_403@" ssh ubuntu@49.233.191.26 << 'EOF'
sudo docker exec -i hoj-mysql mysql -uroot -p'Rjxy_403@' hoj < /opt/hoj/hoj_2026.sql
EOF
```

### 重置 root 用户密码

```bash
sshpass -p "Rjxy_403@" ssh ubuntu@49.233.191.26 << 'EOF'
sudo docker exec hoj-mysql mysql -uroot -p'Rjxy_403@' hoj -e \
  "UPDATE user_info SET number='root', password='9f09812f6e5165b85e258c48901d4d74' WHERE username='root';"
EOF
```

---

## 常见问题及解决方案

### 1. Nacos 连接 Connection refused
**原因**: bootstrap.yml 使用外部 IP，容器内无法访问
**解决**: 修改 bootstrap.yml 使用 `${NACOS_HOST:nacos}:${NACOS_PORT:8848}`

### 2. Redis AUTH called without password configured
**原因**: Redis 无密码但后端尝试认证
**解决**: Nacos 配置中 `password:` 设为空（无值）

### 3. NumberFormatException: "7200000L"
**原因**: YAML 配置中使用了 Java 类型后缀
**解决**: 使用纯数字 `expire: 86400` 而不是 `expire: 86400L`

### 4. 前端构建 OOM (Exit code 137)
**原因**: Node.js 内存不足
**解决**: 增加 `NODE_OPTIONS="--max-old-space-size=1024"`

### 5. Judge Server 无法连接
**原因**: Docker容器IP变化
**解决**: 使用容器名称 `JUDGE_SERVER_IP=hoj-judge`

### 6. F5 刷新页面无限 loading
**原因**: 前端 `getWebsiteConfig()` API 调用失败
**解决**: 确保 `hoj-web.yml` 和 `hoj-switch.yml` 配置正确

### 7. Java 语言运行时错误 (状态 5)
**原因**: Java 编译配置问题
**解决**: 修改 `language.yml`，使用 `Main.class` 替代 `*.class`

### 8. 登录提示"学号/工号不能为空"
**原因**: 登录需要三个字段
**解决**: 提供 username、password、number（学号/工号）

### 9. 判题服务不稳定
**原因**: 服务器内存有限（约 3.4GB）
**解决**: 增加服务器内存或减少并发任务数

---

## 验证部署成功

```bash
sshpass -p "Rjxy_403@" ssh ubuntu@49.233.191.26 << 'EOF'
# 检查所有容器状态
sudo docker ps --format "table {{.Names}}\t{{.Status}}"

# 后端健康检查
curl -s http://localhost:6688/api/public/health

# 判题服务检查
curl -s http://localhost:8088/actuator/health

# 登录测试
curl -s -X POST http://localhost:6688/api/login \
  -H "Content-Type: application/json" \
  -d '{"username":"root","password":"hoj123456","number":"root"}'
EOF
```

---

## 快速运维命令

### 查看服务状态
```bash
sshpass -p "Rjxy_403@" ssh ubuntu@49.233.191.26 "sudo docker ps"
```

### 查看后端日志
```bash
sshpass -p "Rjxy_403@" ssh ubuntu@49.233.191.26 "sudo docker logs hoj-backend --tail 100"
```

### 查看 Judge Server 日志
```bash
sshpass -p "Rjxy_403@" ssh ubuntu@49.233.191.26 "sudo docker logs hoj-judge-server --tail 100"
```

### 重启所有服务
```bash
sshpass -p "Rjxy_403@" ssh ubuntu@49.233.191.26 "cd /opt/hoj && sudo docker-compose restart"
```

### 重启单个服务
```bash
sshpass -p "Rjxy_403@" ssh ubuntu@49.233.191.26 "sudo docker restart hoj-backend"
sshpass -p "Rjxy_403@" ssh ubuntu@49.233.191.26 "sudo docker restart hoj-judge-server"
```

---

## 服务端口映射

| 服务 | 内部端口 | 外部端口 |
|------|----------|----------|
| 前端 (nginx) | 80 | 80 |
| 后端 | 6688 | 6688 |
| 判题服务 | 8088 | 8088 |
| Nacos | 8848/9848 | 8848/9848 |
| MySQL | 3306 | 3306 |
| Redis | 6379 | 6379 |

---

## 注意事项

1. **Redis 无密码**: `.env` 中 `REDIS_PASSWORD=` 为空，Nacos 配置中 `password:` 也为空

2. **Nacos 密码**: 使用 `nacos` 而不是 `hoj123456`

3. **配置格式**: YAML 配置值必须是纯数字/字符串，不能有 Java 类型后缀

4. **完整配置**: 确保四个配置文件都存在且包含所有必要字段

5. **内存限制**: 服务器内存有限，避免在服务器上构建，使用本地构建+上传方式

6. **登录字段**: 需要 username、password、number 三个字段

7. **容器网络**: 使用容器名称（如 `mysql`、`redis`、`nacos`）而不是外部 IP