---
home: true
heroImage: /logo.png
heroText:  HOJ
tagline: 基于分布式、前后端分离的高性能在线评测系统
action:
  - text: 文档介绍 🔔
    link: /introducition/
    type: primary
  - text: 快速部署
    link: /deploy/
features:
- title: 分布式
  details: 支持多台判题服务弹性增减
- title: 高效化
  details: 采用前后端分离，开发迅速，使用高性能可复用判题沙盒
- title: 定制化
  details: 网站高度集中配置，支持定制化修改
- title: 安全化
  details: 判题使用 cgroup 隔离用户程序，网站权限控制完善
- title: 多样化
  details: 独有自身判题服务，同时支持其它知名OJ题目的提交判题
footer: MIT Licensed | Copyright © 2024.04.19 @Author Himit_ZH  QQ Group:598587305、743568562
---

HOJ 是一个基于 Vue、Spring Boot、MySQL、Redis、Nacos 的在线评测系统。

当前部署文档已经统一收敛到仓库内的 `deploy/` 目录。这里保留的是精简版文档站入口；如果你在仓库中阅读，请优先看：

- `deploy/README.md`
- `deploy/docs/01-准备环境.md`
- `deploy/docs/02-单机部署.md`
- `deploy/docs/03-自动化部署.md`
- `deploy/docs/04-运维与常见问题.md`

有任何部署问题或项目 bug，请提交 issue。
