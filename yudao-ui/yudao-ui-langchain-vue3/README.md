# LangChain Vue3 验证台

这是独立于管理端的最小 Vue3 测试页面，仅验证以下链路：

```text
登录 → Spring Boot → Python / LangChain → 流式回答
```

## 启动

```powershell
cd E:\project\ruoyi-vue-pro-master-jdk17\yudao-ui\yudao-ui-langchain-vue3
pnpm install
pnpm dev
```

浏览器打开 `http://127.0.0.1:5174`。

## 前置条件

1. Spring Boot 已启动在 `http://127.0.0.1:48080`。
2. `application-local.yaml` 已设置 `yudao.langchain.enable: true`。
3. FastAPI 已启动并提供 `POST /agent/chat/stream`。

Vite 会将 `/admin-api` 自动转发到本机 Spring Boot，因此浏览器不会直接访问 Python。
