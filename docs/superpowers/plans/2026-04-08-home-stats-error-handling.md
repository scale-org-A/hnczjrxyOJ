# Home Stats Error Handling Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 修复首页最近一周提交统计接口的 500 错误，并统一前后端异常处理边界，避免非关键接口失败被升级成全局异常。

**Architecture:** 后端先修正 Redis 连接密码配置，再让首页统计接口在缓存读取失败时降级到数据库查询并尽量回写缓存。前端在 axios 层增加请求级“跳过全局错误提示”开关，让首页统计组件自己兜底，不再与后端 `GlobalExceptionAdvice` 形成双重报错。

**Tech Stack:** Spring Boot, MyBatis-Plus, Redis/Jedis, Vue 2, Axios, Node-based frontend checks, JUnit

---

### Task 1: 后端失败用例

**Files:**
- Modify: `hoj-springboot/DataBackup/src/test/java/top/hcode/hoj/DataBackupApplicationTests.java`
- Modify: `hoj-springboot/DataBackup/src/main/java/top/hcode/hoj/config/RedisAutoConfig.java`
- Modify: `hoj-springboot/DataBackup/src/main/java/top/hcode/hoj/manager/oj/HomeManager.java`

- [ ] 为 `RedisAutoConfig` 增加密码注入测试，断言 `jedisConfig()` 会把 `hoj.redis.password` 或默认密码写进 `RedisStandaloneConfiguration`。
- [ ] 为 `HomeManager.getLastWeekSubmissionStatistics` 增加缓存读取异常回退测试，模拟 `redisUtils.get(...)` 抛异常后仍会查询 `judgeEntityService` 并返回完整 `SubmissionStatisticsVO`。
- [ ] 运行后端定向测试并确认先失败，再进入实现。

### Task 2: 后端最小修复

**Files:**
- Modify: `hoj-springboot/DataBackup/src/main/resources/application-prod.yml`
- Modify: `hoj-springboot/DataBackup/src/main/java/top/hcode/hoj/config/RedisAutoConfig.java`
- Modify: `hoj-springboot/DataBackup/src/main/java/top/hcode/hoj/manager/oj/HomeManager.java`

- [ ] 在生产配置补齐 Redis 密码项，让 Spring Redis 与自定义 `JedisPoolConfigure` 都能读取密码。
- [ ] 在 `RedisAutoConfig.jedisConfig()` 中恢复 `config.setPassword(...)`。
- [ ] 在 `HomeManager.getLastWeekSubmissionStatistics` 中把缓存读取/写入改成容错逻辑，Redis 失败时记录日志并回退数据库查询，不让首页接口因为缓存层异常直接 500。
- [ ] 重新运行后端定向测试，确认通过。

### Task 3: 前端失败用例

**Files:**
- Modify: `hoj-vue/tests/check-auth-required-pages.js`
- Add: `hoj-vue/tests/check-api-global-error-skip.js`
- Modify: `hoj-vue/src/common/api.js`
- Modify: `hoj-vue/src/components/oj/home/SubmissionStatistic.vue`

- [ ] 增加一个前端检查脚本，断言 axios 支持请求级跳过全局错误提示开关。
- [ ] 在检查脚本里断言首页统计请求携带该开关，并由组件自己兜底处理。
- [ ] 先运行检查脚本确认失败，再改实现。

### Task 4: 前端最小修复

**Files:**
- Modify: `hoj-vue/src/common/api.js`
- Modify: `hoj-vue/src/components/oj/home/SubmissionStatistic.vue`
- Modify: `hoj-vue/package.json`

- [ ] 在 `api.js` 中为 axios 请求配置增加 `skipGlobalErrorHandler` 开关，拦截器遇到该标记时不再弹全局错误消息，但仍返回 rejected promise 供调用方处理。
- [ ] 在 `getLastWeekSubmissionStatistics` 请求上加该标记。
- [ ] 在 `SubmissionStatistic.vue` 里对失败场景做局部兜底，关闭 loading，保持图表默认值，不向上抛出额外异常。
- [ ] 运行前端检查脚本和现有 `npm run test:style`，确认通过。

### Task 5: 端到端验证与部署

**Files:**
- Modify: `nginx.conf`（仅当需要重新发前端产物时）

- [ ] 本地验证接口不再因 Redis 认证失败直接 500。
- [ ] 如需上线，重建或热更新后端容器，并重新验证 `http://49.233.191.26/api/get-last-week-submission-statistics?forceRefresh=false` 返回 200。
- [ ] 验证首页统计接口失败时前端不再出现全局重复报错。
