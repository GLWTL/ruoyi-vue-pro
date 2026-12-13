# myAgent · Java 接入模块

这个模块把 Vue 聊天验证台接入 Python Agent。它接收聊天消息和最近三轮对话，转发登录令牌与租户 ID，并把 Python 返回的回答流式传回前端。

## 请求链路

Vue 聊天验证台 → 芋道 Java 接口 → Python FastAPI → LangGraph Agent

查询订单时，Python Agent 再调用芋道 ERP 的只读接口，获取 MySQL 中的订单和库存数据。回复经 Java 接口流式返回 Vue。

## 从哪读代码

1. `LangChainController.java` 接收前端的流式聊天请求。
2. `LangChainService.java` 将聊天请求交给 Python 客户端。
3. `LangChainClient.java` 调用 FastAPI 的 `/agent/chat/stream`，转发请求并读取流式响应。

## 演示场景

询问「DEMO-SO-002 在演示仓库够发吗？」。Agent 查到缺 3 件，先询问是否查备用仓。用户回复「查」后，Agent 查询备用仓库存，给出能否补足以及补足后的预计剩余库存。

[Python Agent 项目](https://github.com/GLWTL/myAgent) · [Vue 聊天验证台](../yudao-ui/yudao-ui-langchain-vue3) · [ERP 演示数据](../sql/mysql/erp-order-stock-demo.sql)
