# 阶段三：AgentScope 对话历史压缩

**日期：** 2026-06-14
**参与人：** 用户 + AI
**状态：** 已完成实现

---

## 阶段三要做什么

把第⑦层 Chat History 的存储从"简单 ArrayList"换成 AgentScope AutoContextMemory，让它拥有自动压缩能力。

### 为什么需要这个

目前对话历史只增不减，聊 100 轮后发给 AI 的消息里塞了 200 条历史，token 量会爆炸。AgentScope 有 6 种渐进式压缩策略，聊到一定轮数后会自动压缩旧内容、保留重要信息。

### 具体怎么做

1. `pom.xml` 加 AgentScope 依赖（`agentscope-extensions-autocontext-memory`）
2. `SessionHistory` 从 ArrayList 改为用 AutoContextMemory
3. 配置参数（设计文档已有）：
   - `msgThreshold(50)` — 50 轮触发压缩
   - `maxToken(128K)` — token 上限
   - `tokenRatio(0.75)` — 压缩到原 75%
   - `lastKeep(20)` — 保留最近 20 条不压缩
   - `largePayloadThreshold(3K)` — 超过算大消息

### 额外设计决策：时间信息注入

为了防止隔夜消息混淆（用户周一 23:00 聊火锅，周二 08:00 问天气，LLM 看到历史里还挂着火锅会混在一起），在 ContextAssembler 第①层 System Prompt 末尾追加当前时间和上次消息时间。LLM 自己判断时间间隔，自然处理话题切换，不需要清空逻辑。

```
当前时间：2026-06-15 周二 08:05
上次消息：9 小时前（周一 23:00）
```

---

## 怎么检测做的好不好

| 检查项 | 验证方法 | 通过标准 |
|--------|---------|---------|
| 对话正常 | 聊几句 | 回复内容与阶段二一致 |
| 聊很多轮 token 不爆 | 聊 50 轮以上再聊 50 轮 | token 总量不再增长 |
| 时间信息正确 | 启动后看 `/debug context` | 第①层末尾有当前时间和间隔 |
| 隔夜不混淆 | 隔几小时再说话 | LLM 不把旧话题当现在聊 |
| 旧功能正常 | `/exit`、`/help`、`/debug context` | 功能不变 |

## 核心里程碑

第⑦层 Chat History 有了自动压缩能力，聊再多 token 也不爆。LLM 知道当前时间和时间间隔。

---

## 讨论记录

以下记录了用户提出的所有问题和 AI 的完整回答。

---

### 问题一：6 种压缩策略是什么？怎么选择和设置？

**用户提问**：AgentScope AutoContextMemory 的 6 种压缩策略是什么，怎么选和设置？

**AI 回答**：

6 种策略按从轻到重顺序依次执行，直到总 token 满足目标。系统从轻到重依次尝试，如果轻度的能搞定就不继续往下走：

| 顺序 | 策略名称 | 做了什么 |
|------|----------|---------|
| **①** | 压缩历史工具调用 | 把连续的工具调用消息用 LLM 合并摘要，保留关键结果（对 Claw 没啥用，因为目前没用工具） |
| **②** | 卸载大消息（保护最近 N 条） | 超过 largePayloadThreshold 的大消息移出上下文，替换成摘要 + UUID，保留在 offloadContext 里可回溯。最近的 lastKeep 条不碰 |
| **③** | 卸载大消息（不保护） | 同上，但忽略 lastKeep 保护，所有超限大消息都卸载 |
| **④** | LLM 总结前几轮 | 用 LLM 把旧对话（User-Assistant 对）改写成简洁的事实摘要，替换原始对话 |
| **⑤** | LLM 总结当前轮大消息 | 对当前轮的大消息做 LLM 摘要后卸载 |
| **⑥** | 强制压缩当前轮 | 最终兜底：把当前轮所有消息强制压缩到目标 tokenRatio，可能丢细节 |

**用户追问**：没看懂。

**AI 用衣柜类比重新解释**：

想象你有一个超大衣柜（上下文 = 衣柜容量），衣柜有限，对话越多衣服越多，塞不下了就得整理。

- **① 压缩工具调用**（跟你无关）：就是把工具箱里零散的螺丝刀、扳手清单合并成一句"我有工具"
- **② 卸掉大件（保护好衣服）**：把衣柜里最大的羽绒服、棉被拿出来放阁楼（offload），衣柜里只贴张纸条"羽绒服在阁楼编号 #123"。最近 20 件不动
- **③ 卸掉大件（不保护）**：同上但最近 20 件也照拆
- **④ LLM 把旧对话写成摘要**：把去年 365 天的日记压缩成一段话——"用户上周吃了火锅、去了公园、周三加班"
- **⑤ LLM 总结当前轮的大消息**：你今天写了篇 5000 字作文，缩到 500 字
- **⑥ 强制压缩当前轮**：最后手段，不管三七二十一所有东西压缩到 75%，有些细节可能丢失

**对 Claw 来说**：聊 50 轮之内，6 个策略一个都不会触发。50 轮之后大概发生：先检查长消息移到阁楼（①②③），再把旧对话写摘要（④），如果还超再压一压（⑥）。你不需要知道哪个策略什么时候触发，只需要告诉 AutoContextMemory 衣柜容量多大、留多少件当季衣服、超过多大算大件。剩下的它自己决定。

**配置方式**（按设计文档配，直接抄）：

```java
AutoContextConfig.builder()
    .msgThreshold(50)
    .maxToken(128 * 1024)
    .tokenRatio(0.75)
    .lastKeep(20)
    .largePayloadThreshold(3 * 1024)
    .build();
```

---

### 问题二：闲聊话题变化快，需要记这么长的短期记忆吗？

**用户提问**：我们相当于是闲聊，一般话题变化很快，需要记录这么长的短期记忆吗？是不是应该换一个策略？

**AI 回答**：

你说得对，闲聊场景跟任务型 Agent 不一样。话题一换（比如从"加班好累"跳到"周末电影推荐"），前面 3 轮就废了。50 轮短期历史 + LLM 压缩的浪费在于：
- 旧话题内容很快失效
- 花 LLM token 去压缩"今天吃了火锅"这种内容太贵
- 真正该记住的事（爱吃辣、加班多）应该走 Hindsight 长期记忆

**AI 提出三种方案**：

**方案 A：缩小窗口 + 直接丢弃（推荐，不改代码只改参数）**
```
msgThreshold: 10     ← 从 50 改到 10
lastKeep: 5          ← 只保最后 5 条
tokenRatio: 0.5      ← 压缩到 50%
```
效果：聊 10 轮后最早的内容直接丢弃，不花 LLM token 摘要。短期只保最近几轮，长期靠 Hindsight。

**方案 B：不用 AgentScope，自己做滑动窗口**
SessionHistory 直接用固定大小 ArrayDeque，第⑦层 = 最近 15 条，超了就丢最早的。零额外 token 成本。

**方案 C：按话题丢弃（最聪明但实现复杂）**
LLM 检测话题明显变化时主动清空之前的历史。

**用户反馈**：我觉得还是可以长一点，因为其实对话的长度都不长，所以一般不会占用很多 token。

**结论**：用户选择保持原设计 50 轮阈值，继续用 AgentScope。闲聊一轮就一两句话，50 轮加起来也没多少 token，AgentScope 的压缩基本不会触发，等于白送。

---

### 问题三：24h 运行没有会话概念，全局就一个会话吗？

**用户提问**：因为我们的项目是一个 24h 运行的，也就是说没有会话这一说，全局就一个会话吗？

**AI 回答**：

对，Claw 是 24 小时运行的服务器，不存在"会话"这个概念——它就是一直挂在那里等你说话，像一个合租室友。

第⑦层的本质不是"当前会话"，而是"短期记忆"——只保留最近几十轮，跟"会话"没关系。不同记忆的分工是：

| 记忆类型 | 谁管 | 什么时候做的 | 例子 |
|----------|------|------------|------|
| **第⑦层**（短期） | AgentScope | 每次对话自动追加 | 上 3 轮聊了电影 |
| **第⑤层**（长期检索） | Hindsight Recall | 每轮对话前 | "用户上次说过爱吃辣" |
| **第③层**（画像） | Hindsight Reflect | 每天凌晨 | "用户是程序员，熬夜多" |
| **第④层**（规则） | Foresight | 对话后生成 | "每天 8 点提醒吃药" |

SessionHistory 名字起得不太好，它其实就是"最近 N 条消息的缓冲区"。第⑦层满了就自动压缩/丢弃，重要的事必须靠 Hindsight 来记住。

---

### 问题四：长时间没发消息，Claw 会不会把昨天和今天的消息连在一起？

**用户提问**：假如我们一天都没有发消息，他会不会以为昨天的消息和今天是连在一起的，然后导致一些问题？

**AI 回答**：

你说得对，这是个实际问题。不加处理的话，今天 08:00 说话和昨晚 23:00 的话是连在一起的。比如昨晚聊火锅、今早问天气，LLM 看到上下文里还挂着火锅就会混在一起。

**AI 提出两种方案**：

**做法一：空闲超时 → 清空第⑦层**
超过 30 分钟没说话，说明话题段结束，清掉短期历史。代价是用户回来后 Claw 不记得刚才聊过什么——但其实是合理的，因为 Hindsight（阶段四）会接管跨天的重要记忆。

**做法二：在 System Prompt 里告诉 LLM 时间间隔（推荐）**
不清空，而是在第①层末尾动态追加时间信息：
```
当前时间：2026-06-15 周二 08:05
上次消息：9 小时前（周一 23:00）
```
LLM 看到这个自然会认为"隔了一夜了，话题应该换一个，但不排除偶尔提一句昨天的事"。它会自己判断，不需要我们写复杂逻辑。

**用户选择**：做法二。

---

### 问题五：如果有工具，怎么判断哪些内容是工具的？AgentScope 会省略掉吗？

**用户提问**：如果我有工具，他怎么判断哪些内容是工具的，然后他会省略掉？

**AI 回答**：

在纯聊天和工具调用之间，区别在于消息的 role 不一样。普通聊天消息只有 role 和 content，工具调用消息会多出结构：

```
普通聊天消息：
  role: "user"       | content: "今天天气怎么样？"
  role: "assistant"  | content: "还不错"

工具调用消息：
  role: "assistant"  | content: ""   +  tool_calls
  role: "tool"       | content: "{温度:25, 天气:晴}"  +  tool_call_id
```

role: "tool" 这种消息，LLM 和 AgentScope 一看就知道是工具返回的结果，和普通对话内容完全分开。

AgentScope 的策略①不靠猜内容，而是看 role 连续模式：

```
你：今天天气怎么样？          ← user
Claw：让我查一下              ← assistant（纯文本）
Claw：↑ get_weather(北京)    ← assistant（带 tool_calls）
系统：{温度25，晴}           ← tool（工具返回）
Claw：北京今天25度，晴天      ← assistant（纯文本）
```

策略① 识别到连续出现 tool 相关消息（assistant+tool+assistant），就会把中间这一串压缩成一句摘要：

```
压缩前（5 条）：
  "让我查一下" + "↑get_weather" + "{温度25}" + "北京今天25度"
压缩后（1 条）：
  "Claw 查天气得到了结果：北京 25 度，晴天"
```

它不动普通聊天的消息，只压缩工具调用链条——因为工具调用的中间过程对后续推理通常没用，只有最终结果有意义。目前 Claw 没工具，不用担心，到阶段七才涉及。

---

## 待办事项

- [ ] pom.xml 加入 AgentScope 依赖（已添加）
- [ ] 重写 SessionHistory 使用 AutoContextMemory
- [ ] ContextAssembler 第①层追加动态时间信息（做法二）
- [ ] 更新 /debug context 显示时间信息
- [ ] 验证：聊 50 轮以上 token 不涨

---

## 实现增量记录（2026-06-14 实现时补充）

### 压缩策略设置

最终配置在 `AgentScopeMemory.java` 中：

```java
AutoContextConfig config = AutoContextConfig.builder()
    .msgThreshold(50)              // 50 条消息触发压缩
    .maxToken(128 * 1024)         // 最大 token 上限
    .tokenRatio(0.75f)            // 压缩至原 75%
    .lastKeep(20)                 // 保留最近 20 条
    .largePayloadThreshold(3 * 1024)  // 超过算大消息
    .build();
```

LLM 压缩模型（策略①④⑤⑥需要 LLM 做摘要）通过 `GenerateOptions` 传入，与对话使用同一模型（`LlmConfig` 中的 model 名）。

### 为了适配 AgentScope 做了哪些修改

| 修改 | 原因 |
|------|------|
| **Feign → OkHttp** | AgentScope 内部用 OkHttp，Claw 之前用 Feign。两套 HTTP 客户端会重复配置和不同错误处理。 |
| **新增 `OpenAiHttpClient.java`** | OkHttp 封装，含重试拦截器 |
| **删除 `OpenAIClient.java`、`OpenAIClientConfig.java`** | Feign 相关文件 |
| **`ClawApplication.java` 移除 `@EnableFeignClients`** | 不再需要 Feign |
| **删除 `spring-cloud-starter-openfeign` 和 Spring Cloud BOM** | 从 pom.xml 移除 |
| **新增 `config/LlmConfig.java`** | 统一管理 apiKey/url/model，让 AgentScope 的 OpenAIChatModel 也读同一份配置 |
| **`OpenAIProvider.java` 从 `@Value` 改为 `LlmConfig`** | 配置集中一处 |
| **新增 `AgentScopeMemory.java`** | 封装 AutoContextMemory，包含 Claw Message ↔ AgentScope Msg 双向转换 |

### 消息转换做了什么

每次 `add()` 时：

```
Claw Message("user", "你好")
→ Msg.builder().name("user").role(MsgRole.USER).content(List.of(TextBlock.builder().text("你好").build())).build()
```

每次 `getHistory()` 时：

```
AgentScope Msg(role=MsgRole.USER, content=[TextBlock("你好")])
→ Claw Message("user", msg.getTextContent())
```

`getTextContent()` 是 AgentScope Msg 的内置方法，直接提取文本，不需要手动遍历 ContentBlock 列表。

### 配置文件的改动

`application.yml` 结构不变，`LlmdConfig` 自动读取 `openai.api.*` 前缀。

### 测试状态

- 编译通过（26 个源文件零错误）
- 待运行测试对话和 `/debug context`
