# AI 聊天机器人 & 智能客服 RAG-AI-Robot
## 项目简介
一款基于 Spring AI 框架构建的全栈智能对话平台，内置两大核心业务模块：通用对话机器人、私有知识库智能客服。基于 RAG 检索增强、SSE 流式输出、联网实时搜索能力，支持长会话记忆、知识库文件管理、大文件分片上传等完整企业级功能。

## 技术栈
### 后端
Spring Boot 3.x、JDK 21、Spring AI、DeepSeek 大模型、MyBatis Plus、PostgreSQL（业务库+向量库）、RAG 检索、SSE 流式推送、SearXNG 联网搜索、OkHttp3、Jsoup、Docker、Spring Event 事件驱动、自定义 Advisor 组件

### 前端
Vue 3.x、Vite 4、Ant Design Vue、Tailwind CSS、Pinia、Axios、fetch-event-source（SSE 客户端）、Markdown 流式渲染、MD5 文件分片

## 个人角色
全栈独立开发，负责后端服务设计、AI 能力封装、前端页面与交互全流程开发。

## 核心功能与项目职责
### 1. 会话记忆与消息持久化
以 PostgreSQL 同时承载业务数据与向量存储，实现多会话长上下文记忆管理；
自定义 Spring AI Advisor 拦截器，在模型调用前后自动拼接历史对话上下文；
全量持久化流式/非流式问答记录，支持分页查询历史对话，为日志审计、数据分析提供完整数据源。

### 2. 联网实时搜索模块
Docker 本地部署 SearXNG 聚合搜索引擎；
后端基于 OkHttp3 + 自定义线程池 + CompletableFuture 实现并发并行搜索；
Jsoup 清洗网页冗余标签，精简原文内容，外部信息 Token 消耗降低 60%+；
让大模型具备实时、准确的互联网信息检索与回答能力。

### 3. RAG 私有知识库检索增强
自研 RAG Advisor 组件，自动检索 PostgreSQL 向量库私有问答语料；
动态拼接检索内容至提示词模板，实现**专属知识库问答智能客服**，隔离公有大模型通用知识干扰。

### 4. 提示词工程
针对联网搜索、校园客服问答等多场景定制角色提示词；
通过角色约束、输出格式规则、上下文截断策略，大幅提升大模型回答准确性、输出一致性与稳定性。

### 5. 后端业务服务开发
基于 Spring Boot 搭建完整微服务体系，覆盖对话管理、聊天消息分页、知识库 Markdown 文件管理；
使用 Spring Event 发布订阅模式，解耦文件上传、解析、文本向量化异步流程，提升接口响应速度与代码可读性。

### 6. 前端交互页面开发
Vue3 + Vite 搭建单页应用，统一采用 Ant Design Vue + Tailwind CSS 完成聊天界面、知识库管理后台；
基于 SSE 长连接对接后端流式接口，封装流式 Markdown 渲染、聊天气泡、侧边会话列表等通用组件；
Pinia 全局管理模型选择、联网搜索开关等全局状态；实现聊天记录滚动分页加载、会话切换自动加载历史消息。

### 7. 大文件分片上传功能
实现 Markdown 知识库文件分片上传、断点续传、秒传逻辑；
前端 MD5 文件哈希校验，后端分片合并、失败重试机制，大幅提升大文件上传稳定性与传输效率。

## 项目截图

<img width="2559" height="1398" alt="image" src="https://github.com/user-attachments/assets/78ebcdd8-b829-44d5-82bb-0b2a773020c2" />
<img width="2559" height="1399" alt="image" src="https://github.com/user-attachments/assets/3531d57b-fa8b-4e34-93a2-15efcf00b92a" />
<img width="2559" height="1395" alt="image" src="https://github.com/user-attachments/assets/23ed2466-5b32-4dc2-b348-34c575ff47de" />

## 项目目录结构
```
RAG-AI-Robot/
├─ backend/          # Spring Boot 后端服务
├─ frontend/         # Vue3 前端项目
├─ .gitignore        # Git 忽略配置
└─ README.md         # 项目说明文档
```

## 快速启动
### 后端启动前置依赖
1. JDK 21、PostgreSQL（开启 pgvector 向量插件）
2. 部署 SearXNG 搜索服务（Docker）
3. 配置 application.yml 填入大模型 Key、数据库地址、向量库参数

### 前端启动
```bash
# 安装依赖
npm install
# 开发环境运行
npm run dev
```

