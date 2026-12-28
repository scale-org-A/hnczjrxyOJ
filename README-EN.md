# Hcode Online Judge

![logo](./logo.png)

[简体中文](./README.md) | English

This repository is a customized HOJ deployment for school use. The documentation and deployment flow are now unified under [`deploy/`](./deploy/).

## Main Entry Points

- [Deployment Overview](./deploy/README.md)
- [Environment Preparation](./deploy/docs/01-准备环境.md)
- [Single-Server Deployment](./deploy/docs/02-单机部署.md)
- [Automated Deployment and GitHub Secrets](./deploy/docs/03-自动化部署.md)
- [Operations and FAQ](./deploy/docs/04-运维与常见问题.md)

## Project Layout

- `hoj-vue/`: frontend
- `hoj-springboot/`: backend and JudgeServer
- `deploy/`: deployment scripts, compose files, target configs, docs
- `sqlAndsetting/`: SQL and configuration templates
- `sandbox/`: sandbox binaries

## Automated Deployment

The repository already includes:

- workflow: [`.github/workflows/deploy.yml`](./.github/workflows/deploy.yml)
- target config: [`deploy/targets/prod.env`](./deploy/targets/prod.env)

Required repository secrets:

- `DEPLOY_SSH_PRIVATE_KEY`
- `REGISTRY_USERNAME`
- `REGISTRY_PASSWORD`

See [`deploy/docs/03-自动化部署.md`](./deploy/docs/03-自动化部署.md) for setup details.

## Development

Frontend:

```bash
cd hoj-vue
npm install
npm run serve
```

Backend:

```bash
cd hoj-springboot
mvn -pl api,DataBackup,JudgeServer -am package
```
