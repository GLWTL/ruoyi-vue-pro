# myAgent · Java 接入模块

这个模块负责 Vue 聊天页和 Python Agent 之间的通信。Spring Boot 使用当前用户和租户识别会话，读取该会话最近三轮已完成的问答，再和新问题一起交给 Python。Python 返回的内容通过 SSE 流式传给 Vue。完整问答在收到 `done` 后写入 MySQL。

## 请求链路

Vue 聊天页 → 芋道 Java 接口 → Python FastAPI → LangGraph Agent

查询订单时，Python Agent 调用芋道 ERP 的只读接口，获取 MySQL 中的订单与库存数据。回复经 Java 流式返回 Vue。

截图查询时，Vue 通过 `POST /admin-api/ai/langchain/chat/send-image-stream` 提交图片和问题。Java 转发当前用户身份与图片，由 Python 在服务端运行 PaddleOCR、核验单号并返回只读查询结果。问答完成后，Java 将原图随用户消息保存；重新打开会话时，只有会话所属的用户和租户可以读取截图。

修改订购量时，Python Agent 先展示订单号、商品名称和修改前后的数量。用户在同一会话回复「确定」后，Agent 使用当前用户的登录身份调用 `PUT /admin-api/erp/sale-order/update-item-quantity`。ERP 后端校验查询和修改权限、订单审核状态及原订购量，通过后保存指定明细并重新计算订单金额。回复「取消」可以放弃本次修改。

## 从哪读代码

- `LangChainController.java` 接收聊天请求，提供会话列表、历史消息、新建、重命名和删除接口。
- `LangChainService.java` 读取会话上下文，转发流式回答，并在回答完成后保存本轮问答。
- `LangChainConversationService.java` 按用户和租户查询会话、历史和截图。已有数据库可重新执行 [会话建表 SQL](../sql/mysql/langchain-chat-memory.sql) 补齐截图附表。
- `LangChainClient.java` 调用 FastAPI 的 `/agent/chat/stream`，转发登录令牌和租户 ID。
- `ErpSaleOrderController.java` 位于 ERP 模块，提供修改单条销售订单明细订购量的接口。

## 演示场景

询问「DEMO-SO-002 在演示仓库够发吗？」。Agent 查到预计缺 3 件，先问是否查备用仓。回复「查」后，Agent 会核对备用仓能否补足缺口，以及补足后的预计剩余库存。

选一张未审核的订单，问「把这张订单里的某个商品订购量改为 2 件」。核对预览后回复「确定」，再查询订单明细确认新数量。

[项目首页](../README.md) · [Python Agent 项目](https://github.com/GLWTL/myAgent) · [Vue 聊天页](../yudao-ui/yudao-ui-langchain-vue3/README.md) · [ERP 演示数据](../sql/mysql/erp-order-stock-demo.sql)
