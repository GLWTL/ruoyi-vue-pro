# myAgent 智能助手 · Vue 前端

独立的 Vue 3 聊天页，使用芋道账号登录，支持会话管理、流式回答和订单截图查询。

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

## 截图查询

点击输入框左下角的「＋」，选择最多两张 PNG 或 JPEG 截图，每张不超过 2 MB。发送时可以附上「这单够发吗？」或「这些订单一起发，库存够吗？」。截图随消息展示，点击可在当前页面放大；回复完成后，刷新或重新打开会话还可以查看。

Vite 将 `/admin-api` 转发给本机 Spring Boot。截图识别需要在 Python 环境中安装 OCR 依赖，完整步骤见 [Python 项目](https://github.com/GLWTL/myAgent#readme) 和 [项目首页](../../README.md)。
