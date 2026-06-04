# 医伴智答

医伴智答是一个面向患者和医生的双角色 AI 医疗协同平台。

它不是单纯的聊天页，而是一套完整的医疗工作台，包含：

- 患者 AI 问诊
- 健康档案维护
- 查询号源
- 预约挂号 / 取消预约
- 电子病历上传
- 病历 OCR / 文本提取 / AI 摘要
- 医生端查看预约、患者资料、病历和 AI 咨询摘要
- 医生按“具体医生号源”而不是按“科室”查看自己的患者

## 技术栈

- 后端：Spring Boot 3.2
- 前端：Vue 3 + Vite + Element Plus
- 业务库：MySQL
- 对话记忆：MongoDB
- AI：LangChain4j + DashScope / OpenAI Compatible API

## 目录结构

```text
yibanzhida/
├─ yibanzhida_backend/
├─ yibanzhida_frontend/
├─ README.md
└─ run.md
```

## 快速启动

后端：

```powershell
cd d:\medicine_ai\yibanzhida\yibanzhida_backend
mvn spring-boot:run
```

前端：

```powershell
cd d:\medicine_ai\yibanzhida\yibanzhida_frontend
npm install
node .\node_modules\vite\bin\vite.js --host 127.0.0.1
```

访问地址：

```text
http://127.0.0.1:5173
```

## 当前核心功能

### 患者端

- 登录 / 注册
- AI 咨询
- AI 摘要自动生成
- 健康档案维护
- 查询号源
- 预约挂号
- 取消预约
- 上传病历图片 / PDF
- 自动 OCR / 文本提取
- 病历 AI 摘要

### 医生端

- 登录 / 注册
- 医生资料维护
- 号源绑定名正式绑定
- 仅查看自己名下号源的预约
- 仅查看自己名下号源的患者
- 查看患者基础信息
- 查看患者既往病历
- 查看病历解析结果
- 查看患者 AI 咨询摘要与最近咨询记录

## 说明

更详细的运行方式、功能列表和“前端怎么点击才能看到功能”，请直接看：

- [run.md](./run.md)
