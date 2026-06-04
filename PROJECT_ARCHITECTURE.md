# 医伴智答 - 项目架构说明

## 一、项目概述

**医伴智答**是一个基于人工智能的医疗健康咨询系统，旨在为患者提供智能医疗咨询服务，同时为医生提供患者管理工作台。

### 系统定位
- **患者端**：提供AI健康咨询、预约挂号、电子病历管理等服务
- **医生端**：提供患者管理、预约查看、病历查阅等功能

---

## 二、技术架构

### 2.1 技术栈

| 分类 | 技术 | 版本 |
| :--- | :--- | :--- |
| 语言 | Java | 17 |
| 框架 | Spring Boot | 3.2.6 |
| 数据库 | MySQL | 9.6 |
| 文档数据库 | MongoDB | - |
| ORM | MyBatis-Plus | 3.5.11 |
| AI框架 | LangChain4j | 1.0.0-beta3 |
| API文档 | Knife4j (OpenAPI3) | 4.3.0 |
| 前端框架 | Vue.js | - |
| 构建工具 | Maven | 3.9.x |

### 2.2 架构风格

采用**经典的三层架构**（Controller-Service-Repository），结合AI Agent模式实现智能对话功能。

```
┌─────────────────────────────────────────────────────────────────────┐
│                        前端层 (Vue.js)                              │
├─────────────────────────────────────────────────────────────────────┤
│                    Controller 层 (REST API)                         │
│   AuthController │ XiaozhiController │ PatientController           │
│   DoctorController │ AppointmentController │ SystemController      │
├─────────────────────────────────────────────────────────────────────┤
│                       Service 层                                   │
│   AuthService │ AppointmentService │ MedicalRecordService         │
│   ConsultationMessageService │ ConsultationSummaryService         │
├─────────────────────────────────────────────────────────────────────┤
│                       AI Agent 层                                  │
│   XiaozhiAgent │ MemoryChatAssistant │ SeparateChatAssistant      │
├─────────────────────────────────────────────────────────────────────┤
│                       Repository 层                                │
│   MyBatis Mapper │ MongoDB Repository                              │
├─────────────────────────────────────────────────────────────────────┤
│                       数据库层                                      │
│   MySQL (关系型数据) │ MongoDB (聊天记忆)                           │
└─────────────────────────────────────────────────────────────────────┘
```

---

## 三、项目目录结构

```
yibanzhida_backend/
├── src/
│   ├── main/
│   │   ├── java/com/atguigu/java/ai/langchain4j/
│   │   │   ├── controller/          # REST API 控制层
│   │   │   ├── service/             # 业务逻辑层接口
│   │   │   │   └── impl/            # 业务逻辑层实现
│   │   │   ├── mapper/              # MyBatis 数据访问层
│   │   │   ├── entity/              # 数据库实体类
│   │   │   ├── dto/                 # 数据传输对象
│   │   │   ├── config/              # 配置类
│   │   │   ├── assistant/           # AI 助手组件
│   │   │   ├── tools/               # AI 工具函数
│   │   │   ├── store/               # 数据存储组件
│   │   │   ├── exception/           # 异常处理
│   │   │   ├── util/                # 工具类
│   │   │   ├── enums/               # 枚举类
│   │   │   └── XiaozhiApp.java      # Spring Boot 启动类
│   │   └── resources/
│   │       ├── application.properties  # 应用配置
│   │       ├── schema.sql              # 数据库初始化脚本
│   │       ├── mapper/                 # MyBatis XML 映射文件
│   │       └── *.txt                   # 提示词模板文件
│   └── test/                        # 单元测试
├── uploaded-medical-records/         # 上传的病历文件存储目录
└── pom.xml                           # Maven 依赖配置
```

---

## 四、核心功能模块

### 4.1 认证模块

| 功能 | 接口 | 实现位置 |
| :--- | :--- | :--- |
| 用户注册 | `POST /auth/register` | `AuthController.register()` |
| 用户登录 | `POST /auth/login` | `AuthController.login()` |
| 获取当前用户 | `GET /auth/me` | `AuthController.me()` |
| 退出登录 | `POST /auth/logout` | `AuthController.logout()` |

**实现文件**：
- `controller/AuthController.java` - REST API 控制层
- `service/AuthService.java` - 认证服务接口
- `service/impl/AppUserServiceImpl.java` - 用户服务实现
- `mapper/AppUserMapper.java` - 用户数据访问
- `mapper/UserSessionMapper.java` - 会话数据访问
- `entity/AppUser.java` - 用户实体
- `entity/UserSession.java` - 会话实体

---

### 4.2 AI智能咨询模块（医伴智答）

| 功能 | 接口 | 实现位置 |
| :--- | :--- | :--- |
| AI对话（流式输出） | `POST /xiaozhi/chat` | `XiaozhiController.chat()` |

**核心实现**：

```
XiaozhiController (REST入口)
        │
        ▼
XiaozhiAgent (AI代理，协调多个助手)
        │
        ├── MemoryChatAssistant (带记忆的对话助手)
        │       └── 使用MongoDB存储聊天记忆
        │
        ├── SeparateChatAssistant (独立对话助手)
        │
        └── AppointmentTools (预约工具)
                └── 调用AppointmentService进行预约操作
```

**实现文件**：
- `controller/XiaozhiController.java` - REST API 控制层
- `assistant/XiaozhiAgent.java` - 主AI代理
- `assistant/MemoryChatAssistant.java` - 带记忆的聊天助手
- `assistant/SeparateChatAssistant.java` - 独立聊天助手
- `tools/AppointmentTools.java` - 预约相关工具函数
- `store/MongoChatMemoryStore.java` - MongoDB聊天记忆存储
- `config/XiaozhiAgentConfig.java` - AI代理配置
- `config/MemoryChatAssistantConfig.java` - 记忆助手配置

---

### 4.3 患者工作台模块

| 功能 | 接口 | 实现位置 |
| :--- | :--- | :--- |
| 患者首页数据 | `GET /patient/dashboard` | `PatientController.dashboard()` |
| 更新患者资料 | `PUT /patient/profile` | `PatientController.updateProfile()` |
| 查询我的预约 | `GET /patient/appointments` | `PatientController.myAppointments()` |
| 创建预约 | `POST /patient/appointments` | `PatientController.createAppointment()` |
| 取消预约 | `DELETE /patient/appointments/{id}` | `PatientController.cancelAppointment()` |
| 上传电子病历 | `POST /patient/records/upload` | `PatientController.uploadRecord()` |
| 查询我的病历 | `GET /patient/records` | `PatientController.myRecords()` |
| AI咨询摘要 | `GET /patient/consultation-summary` | `PatientController.consultationSummary()` |

**实现文件**：
- `controller/PatientController.java` - REST API 控制层
- `service/PatientProfileService.java` - 患者资料服务
- `service/AppointmentService.java` - 预约服务
- `service/MedicalRecordService.java` - 病历服务
- `service/MedicalImageStorageService.java` - 图片存储服务
- `service/MedicalRecordAnalysisService.java` - 病历分析服务
- `service/ConsultationMessageService.java` - 咨询消息服务
- `service/ConsultationSummaryService.java` - 咨询摘要服务
- `entity/PatientProfile.java` - 患者资料实体
- `entity/Appointment.java` - 预约实体
- `entity/MedicalRecord.java` - 病历实体
- `entity/ConsultationMessage.java` - 咨询消息实体

---

### 4.4 医生工作台模块

| 功能 | 接口 | 实现位置 |
| :--- | :--- | :--- |
| 医生首页数据 | `GET /doctor/dashboard` | `DoctorController.dashboard()` |
| 更新医生资料 | `PUT /doctor/profile` | `DoctorController.updateProfile()` |
| 查看患者详情 | `GET /doctor/patients/{patientUserId}` | `DoctorController.patientDetail()` |

**实现文件**：
- `controller/DoctorController.java` - REST API 控制层
- `service/DoctorProfileService.java` - 医生资料服务
- `entity/DoctorProfile.java` - 医生资料实体

---

### 4.5 预约管理模块

| 功能 | 接口 | 实现位置 |
| :--- | :--- | :--- |
| 查询号源可用性 | 内部调用 | `AppointmentServiceImpl.queryAvailability()` |
| 分配医生 | 内部调用 | `AppointmentServiceImpl.assignDoctor()` |
| 绑定医生预约 | 内部调用 | `AppointmentServiceImpl.bindDoctorAppointments()` |

**实现文件**：
- `controller/AppointmentController.java` - 预约管理API（通用）
- `service/AppointmentService.java` - 预约服务接口
- `service/impl/AppointmentServiceImpl.java` - 预约服务实现
- `mapper/AppointmentMapper.java` - 预约数据访问
- `entity/Appointment.java` - 预约实体

---

### 4.6 系统状态模块

| 功能 | 接口 | 实现位置 |
| :--- | :--- | :--- |
| 健康检查 | `GET /health` | `SystemController.health()` |

**实现文件**：
- `controller/SystemController.java` - 系统状态API

---

## 五、数据库设计

### 5.1 MySQL 数据表

| 表名 | 描述 | 主要字段 |
| :--- | :--- | :--- |
| `app_user` | 用户基础信息 | id, username, password_hash, role, display_name, memory_id |
| `patient_profile` | 患者详细资料 | id, user_id, full_name, phone, gender, age, id_card, allergies, chronic_conditions |
| `doctor_profile` | 医生详细资料 | id, user_id, full_name, department, title, schedule_doctor_name |
| `appointment` | 预约记录 | id, patient_user_id, username, department, appointment_date, appointment_time, doctor_name |
| `medical_record` | 电子病历 | id, patient_user_id, file_name, file_url, extracted_text, ai_summary |
| `consultation_message` | 咨询消息 | id, patient_user_id, memory_id, message_role, content |
| `user_session` | 用户会话 | id, user_id, token, expires_at |

### 5.2 MongoDB 集合

| 集合名 | 描述 |
| :--- | :--- |
| `chat_memory` | AI聊天记忆存储（LangChain4j自动管理） |

---

## 六、AI能力集成

### 6.1 大语言模型配置

系统支持多种LLM提供商：

| 配置项 | 值 | 说明 |
| :--- | :--- | :--- |
| Ollama | `deepseek-r1:1.5b` | 本地部署模型 |
| 阿里云通义千问 | `qwen-max`, `qwen-plus` | 云端大模型 |
| DeepSeek | `deepseek-v3` | 兼容OpenAI格式 |

### 6.2 向量嵌入配置

| 配置项 | 值 | 说明 |
| :--- | :--- | :--- |
| 嵌入模型 | `text-embedding-v3` | 阿里云通义向量模型 |

### 6.3 工具调用

AI代理可以调用以下工具：
- `AppointmentTools.queryAvailability()` - 查询号源可用性
- `AppointmentTools.createAppointment()` - 创建预约
- `CalculatorTools` - 计算器工具

---

## 七、安全机制

### 7.1 用户认证

- **Token机制**：登录后返回JWT-like token，存储在`user_session`表
- **会话管理**：token有效期管理，支持退出登录

### 7.2 角色权限

| 角色 | 标识 | 可访问模块 |
| :--- | :--- | :--- |
| 患者 | `PATIENT` | `/patient/*`, `/xiaozhi/*` |
| 医生 | `DOCTOR` | `/doctor/*`, `/xiaozhi/*` |

### 7.3 请求拦截

- `AuthInterceptor.java` - 统一认证拦截器
- 自动解析请求头中的token，验证用户身份
- 根据角色过滤访问权限

---

## 八、启动与运行

### 8.1 环境要求

- JDK 17+
- MySQL 8.0+（服务名：MySQL96）
- MongoDB（默认端口：27017）

### 8.2 配置文件

关键配置（`application.properties`）：

```properties
# 服务端口
server.port=8080

# MySQL配置
spring.datasource.url=jdbc:mysql://localhost:3306/yibanzhida?useUnicode=true&characterEncoding=UTF-8&serverTimezone=Asia/Shanghai&useSSL=false&createDatabaseIfNotExist=true&allowPublicKeyRetrieval=true
spring.datasource.username=root
spring.datasource.password=wyj20060326

# MongoDB配置
spring.data.mongodb.uri=mongodb://localhost:27017/chat_memory_db

# AI配置（阿里云DashScope）
langchain4j.community.dashscope.chat-model.api-key=sk-xxx
langchain4j.community.dashscope.embedding-model.api-key=sk-xxx
```

### 8.3 启动命令

```bash
cd yibanzhida_backend
mvn spring-boot:run
```

### 8.4 服务验证

```bash
# 健康检查
curl http://localhost:8080/health

# API文档
http://localhost:8080/doc.html
```

---

## 九、测试覆盖

项目包含以下单元测试：

| 测试文件 | 测试内容 |
| :--- | :--- |
| `AIServiceTest.java` | AI服务基础测试 |
| `AppointmentServiceTest.java` | 预约服务测试 |
| `ChatMemoryTest.java` | 聊天记忆功能测试 |
| `EmbeddingTest.java` | 向量嵌入测试 |
| `LLMTest.java` | 大语言模型调用测试 |
| `MongoCrudTest.java` | MongoDB操作测试 |
| `PromptTest.java` | 提示词模板测试 |
| `RAGTest.java` | RAG检索增强生成测试 |
| `ToolsTest.java` | 工具函数测试 |

---

## 十、总结

### 核心价值

1. **AI驱动的健康咨询**：基于LangChain4j实现智能对话，支持上下文记忆
2. **完整的患者管理**：从预约挂号到病历管理的全流程覆盖
3. **医生工作台**：为医生提供患者管理和诊疗辅助功能
4. **电子病历AI分析**：自动提取病历文本并生成摘要

### 技术亮点

- **多LLM支持**：同时支持本地Ollama和云端API
- **RAG检索增强**：结合知识库提供更准确的回答
- **流式输出**：对话响应采用Server-Sent Events实时推送
- **MongoDB记忆存储**：实现长对话上下文管理
- **OpenAPI文档**：集成Knife4j提供完整的API文档