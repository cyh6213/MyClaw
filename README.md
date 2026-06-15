# Claw - 个人聊天 AI 助手

> 一个基于 Spring Boot 的个人聊天 AI 助手，支持长期记忆、上下文管理等智能功能。

## 🎯 项目目标

打造一个能够像朋友一样聊天的 AI 助手，具备以下核心能力：

- **长期记忆**：记住用户的偏好、习惯和历史对话
- **智能上下文**：理解对话语境，提供连贯的回复
- **主动交互**：根据用户状态主动发起对话

## 🛠️ 技术栈

| 组件 | 技术 | 版本 |
|------|------|------|
| 语言 | Java | 17 |
| 框架 | Spring Boot | 3.3.0 |
| HTTP 客户端 | OkHttp | 4.12.0 |
| LLM 服务 | SiliconFlow | DeepSeek-V4-Flash |
| 长期记忆 | EverMemOS Hindsight | Docker |

## ✨ 功能特性

### 已实现

- **阶段一**：基础架构搭建，LLM API 接入
- **阶段二**：7 层上下文模型设计与实现
- **阶段三**：滑动窗口短期记忆（聊天历史管理）
- **阶段四**：Hindsight 长期记忆系统接入

### 待实现

- **阶段五**：Foresight 规则引擎（预留接入 EverMemOS）
- **阶段六**：Persona + Life 个性化角色

## 🏗️ 7 层上下文模型

```
┌─────────────────────────────────────────────────────────────────┐
│ ① System Prompt          → 系统提示词（固定基底 + 时间信息）     │
├─────────────────────────────────────────────────────────────────┤
│ ② Persona + Life         → 角色设定与生活故事（阶段六）         │
├─────────────────────────────────────────────────────────────────┤
│ ③ Mental Model           → 用户画像/心智模型（阶段四）          │
├─────────────────────────────────────────────────────────────────┤
│ ④ Foresight Rules        → 规则引擎（阶段五，预留）            │
├─────────────────────────────────────────────────────────────────┤
│ ⑤ Hindsight Recall       → 长期记忆检索（阶段四）              │
├─────────────────────────────────────────────────────────────────┤
│ ⑥ User Input             → 当前用户输入                        │
├─────────────────────────────────────────────────────────────────┤
│ ⑦ Chat History           → 近期对话历史（滑动窗口）             │
└─────────────────────────────────────────────────────────────────┘
```

## 🚀 快速开始

### 环境要求

- JDK 17+
- Maven 3.6+
- Docker（用于运行 Hindsight 服务）

### 运行步骤

1. **启动 Hindsight 服务**

```bash
docker run -d --name hindsight -p 8081:8081 evermemos/hindsight:latest
```

2. **配置 API Key**

编辑 `src/main/resources/application.yml`：

```yaml
claw:
  llm:
    api-key: your-siliconflow-api-key
```

3. **编译运行**

```bash
mvn clean compile
mvn spring-boot:run
```

4. **使用方式**

```bash
# 启动后进入交互模式
你好
/help           # 查看命令帮助
/debug context  # 查看当前上下文结构
/exit           # 退出
```

## 📁 项目结构

```
src/main/java/com/claw/
├── cli/              # 命令行交互模块
│   ├── CliRunner.java      # 聊天主循环
│   ├── CliRenderer.java    # 终端渲染器
│   ├── CliInputAdapter.java # 输入适配器
│   └── InputAdapter.java   # 输入接口
├── context/          # 上下文组装模块
│   ├── ContextAssembler.java # 7层上下文组装器
│   ├── MentalModelCache.java # 用户画像缓存
│   └── LifeLineProvider.java # 角色线提供者
├── llm/              # LLM 接口模块
│   ├── LLMProvider.java     # LLM 抽象接口
│   ├── OpenAIProvider.java  # OpenAI 兼容实现
│   ├── OpenAiHttpClient.java # HTTP 客户端
│   └── dto/                 # API 数据传输对象
├── memory/           # 记忆模块
│   ├── HindsightClient.java # Hindsight 客户端
│   └── SessionHistory.java  # 会话历史管理
├── common/           # 通用组件
│   ├── Message.java         # 消息模型
│   └── SystemPrompt.java    # 系统提示词
├── config/           # 配置类
│   └── LlmConfig.java       # LLM 配置
└── ClawApplication.java     # Spring Boot 启动类
```

## 📋 开发计划

| 阶段 | 名称 | 状态 | 描述 |
|------|------|------|------|
| 阶段一 | 基础架构 | ✅ | LLM API 接入、项目骨架 |
| 阶段二 | 上下文模型 | ✅ | 7层上下文设计与组装 |
| 阶段三 | 短期记忆 | ✅ | 滑动窗口聊天历史 |
| 阶段四 | 长期记忆 | ✅ | Hindsight 接入 |
| 阶段五 | 规则引擎 | ⏳ | Foresight（预留） |
| 阶段六 | 个性化角色 | ⏳ | Persona + Life |

## 📝 日志与文档

- `修改日志/` - 开发过程记录
- `设计文档/` - 架构设计文档
- `错题本/` - 错误记录与解决方案

## 🤝 贡献

欢迎提交 Issue 和 Pull Request！

## 📄 许可证

MIT License

---

*Made with ❤️ for personal AI assistant*
