# 部署总览

`deploy/` 是当前仓库唯一推荐维护的部署入口。部署思路很简单：

1. 在本地或 CI 构建业务镜像
2. 推送到镜像仓库
3. 服务器拉取镜像并用 `docker compose` 运行

## 目录

```text
deploy/
├── README.md
├── compose/
│   ├── docker-compose.yml
│   └── .env.example
├── docs/
│   ├── 01-准备环境.md
│   ├── 02-单机部署.md
│   ├── 03-自动化部署.md
│   └── 04-运维与常见问题.md
├── targets/
│   └── prod.env
└── scripts/
    ├── build-images.sh
    ├── push-images.sh
    ├── export-target-env.sh
    ├── sync-deploy-env-from-target.sh
    └── deploy.sh
```

## 文档入口

- [准备环境](./docs/01-准备环境.md)
- [单机部署](./docs/02-单机部署.md)
- [自动化部署与 GitHub Secrets](./docs/03-自动化部署.md)
- [运维与常见问题](./docs/04-运维与常见问题.md)

## 首次部署

1. 构建并推送镜像：

```bash
bash deploy/scripts/build-images.sh --registry ghcr.io --namespace <命名空间> --tag <标签> --push
```

2. 服务器登录镜像仓库：

```bash
docker login ghcr.io -u <用户名>
```

3. 初始化部署参数：

```bash
bash deploy/scripts/deploy.sh init
```

4. 启动服务：

```bash
bash deploy/scripts/deploy.sh deploy
```

## 自动化部署

仓库已经内置：

- 工作流：[../.github/workflows/deploy.yml](../.github/workflows/deploy.yml)
- 目标配置：[./targets/prod.env](./targets/prod.env)

GitHub 仓库 Secrets 需要配置：

- `DEPLOY_SSH_PRIVATE_KEY`
- `REGISTRY_USERNAME`
- `REGISTRY_PASSWORD`

首次自动化部署前，仍然建议先在服务器手工跑通一次 `init + deploy`。后续版本更新再交给 GitHub Actions。

## 常用命令

```bash
bash deploy/scripts/deploy.sh init
bash deploy/scripts/deploy.sh deploy
bash deploy/scripts/deploy.sh update
bash deploy/scripts/deploy.sh status
bash deploy/scripts/deploy.sh logs
bash deploy/scripts/deploy.sh logs hoj-backend
```
