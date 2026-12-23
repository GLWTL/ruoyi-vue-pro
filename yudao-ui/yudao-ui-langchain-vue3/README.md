# myAgent 智能助手 · Vue 前端

独立的 Vue 3 聊天页，使用芋道账号登录，支持会话管理、历史消息和流式回答。

## 启动

准备 Node.js（满足 [package.json](package.json) 的版本要求）和 pnpm，然后在仓库根目录运行：

```powershell
cd yudao-ui/yudao-ui-langchain-vue3
pnpm install
pnpm dev
```

[打开本地聊天页](http://127.0.0.1:5174)。

## 前置条件

1. Spring Boot 正在 `127.0.0.1:48080` 运行，`application-local.yaml` 已设置 `yudao.langchain.enable: true`。
2. MySQL 已导入 [会话建表 SQL](../../sql/mysql/langchain-chat-memory.sql)，并准备好可用于登录的芋道账号。
3. Python FastAPI 正在运行，并提供 `POST /agent/chat/stream`。

Vite 将 `/admin-api` 转发给本机 Spring Boot。Java 负责会话持久化及 Python 转发。完整的依赖和演示步骤见 [项目首页](../../README.md)。
