# 阶段四：Hindsight 长期记忆接入

**日期：** 2026-06-14 ~ 2026-06-15
**参与人：** 用户 + AI
**状态：** 进行中

---

## 阶段四要做什么

部署 Hindsight（Docker 容器），让它成为 Claw 的长期记忆。提供三个核心能力：

| 接口 | 什么时候调 | 做了什么 |
|------|-----------|---------|
| `retain(本轮对话)` | 每轮对话后 | 把对话存入 Hindsight 的 PostgreSQL |
| `recall(用户输入)` | 每轮对话前 | 搜索与输入相关的历史记忆，结果填入第⑤层 |
| `reflect()` | 每天凌晨 2 点 | 分析全天对话生成用户画像，结果填入第③层 |

### 架构变化

```
改之前：
  第①~⑦层（全部在当前进程内存中）
  每轮对话后 → 忘记

改之后：
  第①~⑦层（短期记忆在进程内存）
  每轮对话后 → Hindsight retain（长期存储）
  每轮对话前 → Hindsight recall → 第⑤层
  每天凌晨 2 点 → Hindsight reflect → 第③层
```

---

## 讨论记录

### 问题一：4o 配置和部署

**用户提问**：Docker 部署 Hindsight 需要什么配置？

**AI 回答**：
- LLM API：使用 SiliconFlow 兼容 OpenAI 的 API
- LLM 模型：Qwen/Qwen2.5-7B-Instruct
- LLM 地址：https://api.siliconflow.cn/v1
- 端口：8888（HTTP API）/ 9999（MCP）

### 遇到的问题

1. **ghcr.io 下载慢 / 卡住**
   - 原始镜像源 `ghcr.io` 在国内网络下无法下载，用户配置了国内镜像源后成功拉取
   - 镜像配置：registry-mirrors 包含 ghcr.nju.edu.cn, docker.nju.edu.cn, docker.1ms.run

2. **HuggingFace 模型下载失败**
   - Hindsight 启动时需要下载 BAAI/bge-small-en-v1.5 和 cross-encoder/ms-marco-MiniLM-L-6-v2
   - 在容器内添加 `HF_ENDPOINT=https://hf-mirror.com` 环境变量后成功下载

3. **默认 LLM 配置**
   - Hindsight 默认使用 gpt-4o-mini（OpenAI），Claw 用的是 SiliconFlow
   - 通过环境变量 HINDSIGHT_API_LLM_BASE_URL 和 HINDSIGHT_API_LLM_MODEL 指定

### 部署命令

```bash
docker run -d --pull never --name hindsight \
  -p 8888:8888 -p 9999:9999 \
  -e HINDSIGHT_API_LLM_API_KEY=sk-xxx \
  -e HINDSIGHT_API_LLM_BASE_URL=https://api.siliconflow.cn/v1 \
  -e HINDSIGHT_API_LLM_MODEL=Qwen/Qwen2.5-7B-Instruct \
  -e HF_ENDPOINT=https://hf-mirror.com \
  ghcr.io/vectorize-io/hindsight:latest
```

### API 确认

Hindsight 0.8.2 的 API 路径：

| 操作 | 路径 |
|------|------|
| 存储记忆 | `POST /v1/default/banks/{bank_id}/memories` |
| 检索记忆 | `POST /v1/default/banks/{bank_id}/memories/recall` |
| 反思生成 | `POST /v1/default/banks/{bank_id}/reflect` |

---

## 待办事项

- [x] Docker Desktop 安装确认
- [x] 拉取 Hindsight 镜像（国内镜像源）
- [x] 配置 HuggingFace 国内镜像
- [x] 配置 SiliconFlow LLM 参数
- [x] 启动 Hindsight 容器
- [x] 验证 API 可用（banks 列表返回空数组）
- [ ] 编写 HindsightClient.java 封装 retain/recall/reflect
- [ ] 替换内存中的占位 HindsightClient
- [ ] 接入 ContextAssembler：recall → 第⑤层
- [ ] 接入 CliRunner：对话后 retain
- [ ] 添加 @Scheduled reflect
- [ ] 测试：跨对话记忆
