# 阶段二：ContextAssembler 设计说明

**日期：** 2026-06-14
**参与人：** 用户 + AI
**状态：** ✅ 已完成

## 阶段二要做什么

将 Chat Loop 从"直连 LLM"改造成"通过 ContextAssembler 拼装 7 层上下文后再调 LLM"。

改造前后对比：

```
改造前：用户输入 → LLM → 输出
改造后：用户输入 → ContextAssembler.assemble() → LLM → 输出
```

## 实现记录

### 新增/修改的文件

| 文件 | 说明 |
|------|------|
| `context/ContextAssembler.java` | 核心编排器，7 层组装逻辑 + `/debug context` 诊断 |
| `context/LifeLineProvider.java` | 人格提供者占位（阶段六实现） |
| `context/MentalModelCache.java` | 用户画像缓存占位（阶段四实现） |
| `memory/SessionHistory.java` | 会话历史存储（阶段二用简单列表，阶段三换 AgentScope） |
| `memory/HindsightClient.java` | 长期记忆客户端占位（阶段四实现） |
| `foresight/ForesightEngine.java` | 规则引擎占位（阶段五实现） |
| `cli/CliRunner.java` | 重构为通过 ContextAssembler.assemble() 调 LLM |
| `cli/CliRenderer.java` | 帮助提示增加 `/debug context` |
| `llm/OpenAIProvider.java` | 修复 SiliconFlow 返回空 content 不报错的问题 |

### 修复记录：SiliconFlow 空回复

**问题现象**：某些输入后 Claw 输出空白（`19:45 Claw` 后无内容，直接跳用户输入提示）。

**根因**：SiliconFlow 有时返回 `content = ""`（空字符串），但 `choices` 数组非空。原有代码只检查了 `choices` 是否为空，没检查 `content` 是否为空白字符串，导致静默输出空白。

**修复方式**：
1. 检查 `content == null || content.isBlank()` → 触发一次自动重试
2. 重试后仍空白 → 输出兜底消息"嗯，刚才走神了一下，你想说什么来着？"
3. 同时记录 WARN/ERROR 日志以便后续排查

**测试结果**：修复后对话正常，空回复不再出现。

### 验证结果

| 检查项 | 验证方法 | 通过标准 | 状态 |
|--------|---------|---------|------|
| 对话不退化 | 聊几句 | 回复内容与阶段一一致 | ✅ |
| 组装 7 层 | 输入 `/debug context` | 打印完整结构：①非空 ✅，②③④⑤为空占位 | ✅ |
| 历史连续 | 聊 3 轮以上 | AI 能引用之前聊过的话 | ✅ |
| 旧命令正常 | `/exit`、`/help` | 功能不变 | ✅ |
| 空层保护 | 检查代码 | 空字符串/空列表不注入上下文 | ✅ |
| 空回复修复 | 输入之前会空回复的问题 | 不再出现空白行，有兜底消息 | ✅ |

## 7 层上下文结构

发给 LLM 的消息严格按 7 层拼接，顺序固定：

| 层 | 内容 | role | 来源 | 就绪时间 |
|----|------|------|------|---------|
| ① | System Prompt（固定基底） | system | 代码硬编码 | 阶段一已就绪 |
| ② | Persona + Life（人格生活线） | system | H2 表 agent_life | 阶段六 |
| ③ | Mental Model（用户画像） | system | Hindsight Reflect | 阶段四 |
| ④ | Foresight Rules（命中规则） | system | H2 表 foresight_entry | 阶段五 |
| ⑤ | Hindsight Recall（相关记忆） | user | Hindsight API | 阶段四 |
| ⑥ | 本轮用户输入 | user | Input Adapter | 阶段一已就绪 |
| ⑦ | Chat History（对话历史） | user/assistant | AgentScope 或简单列表 | 阶段三 |

阶段二实现时，②③④⑤为空（用空值保护不注入），①和⑥有数据，⑦用简单列表。

## /debug context 诊断命令

输入 `/debug context` 打印当前拼出的 7 层结构，用于验证：

```
╔═ ContextAssembler Debug ════════════════════
║
║ ① System Prompt
║   role: system | content: "你是 Claw..."
║   (非空) ✅
║
║ ② Persona + Life
║   结果：空（阶段六实现）
║
║ ③ Mental Model → 空（阶段四实现）
║ ④ Foresight Rules → 空（阶段五实现）
║ ⑤ Hindsight Recall → 空（阶段四实现）
║
║ ⑥ 本轮输入：xxx
║
║ ⑦ Chat History
║   role: user | content: "你好"
║   role: assistant | content: "你好呀"
║   (共 N 条消息)
║
╚═══════════════════════════════════════════════
```

目的：每阶段填一个新层后，用此命令确认数据已注入、不干扰其他层。

## 验证清单

| 检查项 | 验证方法 | 通过标准 |
|--------|---------|---------|
| 对话不退化 | 聊几句 | 回复内容与阶段一一致 |
| 组装 7 层 | 输入 `/debug context` | 打印完整结构，空层不报错 |
| 历史连续 | 聊 3 轮以上 | AI 能引用之前聊过的话 |
| 旧命令正常 | `/exit`、`/help` | 功能不变 |
| 空层保护 | 检查代码 | 空字符串/空列表不注入上下文 |

## 核心里程碑

Chat Loop 通过 ContextAssembler 编排，后续阶段三~六只往 7 层填数据，不改主流程
✅ 已完成
