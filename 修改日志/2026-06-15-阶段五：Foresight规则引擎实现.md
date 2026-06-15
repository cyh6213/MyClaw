# 阶段五：Foresight 规则引擎实现

**日期**：2026-06-15  
**状态**：进行中  
**作者**：Claw Developer

---

## 一、任务概述

### 1.1 目标
实现 Foresight 规则引擎，让 Claw 能够：
- **规则提取**：从对话中自动识别并提取规则（如"明天8点提醒我"）
- **规则匹配**：对话时匹配已存储的规则，约束回复行为
- **定时触发**：Heartbeat 定时器扫描并执行到期规则

### 1.2 核心能力
| 能力 | 描述 |
|------|------|
| 定时提醒 | "明天8点提醒我开会" → 到时自动提醒 |
| 偏好约束 | "我怕辣" → 推荐菜时避开辣的 |
| 规则管理 | 支持查看、删除规则 |

---

## 二、详细步骤

### Step 1：创建 ForesightEntry 实体类
**文件**：`src/main/java/com/claw/foresight/ForesightEntry.java`

```java
@Entity
@Table(name = "foresight_entry")
@Data
public class ForesightEntry {
    @Id
    private String id;
    private String trigger;        // 触发条件（关键词或时间）
    private String action;         // 执行动作
    private Integer validityDays;  // 有效天数
    private LocalDateTime expiresAt;
    private Boolean executed;      // 是否已执行（一次性规则）
    private Boolean recurring;     // 是否重复触发
    private LocalDateTime createdAt;
}
```

### Step 2：创建 ForesightRepository
**文件**：`src/main/java/com/claw/foresight/ForesightRepository.java`

```java
public interface ForesightRepository extends JpaRepository<ForesightEntry, String> {
    List<ForesightEntry> findByExpiresAtAfterAndExecutedFalse(LocalDateTime now);
    List<ForesightEntry> findAll();
}
```

### Step 3：实现 ForesightEngine
**文件**：`src/main/java/com/claw/foresight/ForesightEngine.java`

实现三个核心方法：
1. `generateAfterChat()` - 对话后规则提取
2. `match()` - 对话时规则匹配
3. `heartbeat()` - 定时扫描

### Step 4：集成到 ContextAssembler
在 ContextAssembler 的第④层注入 Foresight 规则。

### Step 5：添加 CLI 指令
| 指令 | 功能 |
|------|------|
| `/规则列表` | 查看所有规则 |
| `/规则删除 <id>` | 删除指定规则 |
| `/规则清空` | 清空所有规则 |

---

## 三、测试方法

### 3.1 测试用例

#### 用例 1：定时提醒
**步骤**：
1. 启动 Claw
2. 输入 `明天早上8点提醒我开会`
3. 等待到指定时间（或修改系统时间测试）
**通过标准**：自动输出 `[提醒] 你设定的会议时间到了~`

#### 用例 2：偏好约束
**步骤**：
1. 输入 `我怕辣`
2. 输入 `/规则列表` 确认规则已生成
3. 输入 `推荐一家餐厅`
**通过标准**：回复中包含"不辣"、"清淡"等关键词

#### 用例 3：规则管理
**步骤**：
1. 输入 `/规则列表`
2. 输入 `/规则清空`
3. 再次输入 `/规则列表`
**通过标准**：规则被正确列出和删除

#### 用例 4：Heartbeat 定时扫描
**步骤**：
1. 设置一条 1 分钟后触发的规则
2. 等待 1 分钟
**通过标准**：规则被触发执行

### 3.2 验证方法
| 验证项 | 方法 |
|--------|------|
| 规则存储 | 查看 H2 数据库 `foresight_entry` 表 |
| 规则匹配 | 输入 `/debug context` 查看第④层 |
| 定时触发 | 查看控制台日志是否有 `[提醒]` 输出 |

---

## 四、用户问答记录

### Q1：Foresight 帮我做了什么？
**A**：Foresight 提供了规则引擎的架构设计、数据模型和接口定义。我们需要实现具体的规则提取 Prompt、匹配逻辑和 Heartbeat 定时器。

### Q2：Heartbeat 是 Foresight 实现的吗？
**A**：Heartbeat 是 ForesightEngine 的一部分，需要我们用 `@Scheduled` 注解实现定时任务。

### Q3：规则提取的 Prompt 需要自己写吗？
**A**：是的，需要编写引导 LLM 识别规则的 Prompt，例如：
```
请分析以下对话，判断是否需要生成规则...
```

### Q4：会不会造成规则爆炸？
**A**：不会，设计了多层防爆炸机制：
- 每条规则有有效期，到期自动失效
- 重复规则会自动合并去重
- 支持规则优先级覆盖
- 最大规则数限制（默认100条）
- 用户可手动管理规则

### Q5：Foresight 和 Hindsight 有什么区别？
**A**：
| 维度 | Foresight | Hindsight |
|------|-----------|-----------|
| 存储内容 | 规则（条件→动作） | 事实（经历、观察） |
| 匹配方式 | 精确匹配（关键词/时间） | 语义检索（向量） |
| 用途 | 约束行为（提醒、偏好） | 提供背景（回忆） |
| 生命周期 | 中短期（几天~几周） | 长期（永久） |

---

## 五、预期效果

### 场景演示

**场景 1：定时提醒**
```
用户：明天早上8点提醒我开会
Claw：好的，明天早上8点提醒你开会

（第二天早上8点）
[提醒] 你设定的会议时间到了~
```

**场景 2：偏好约束**
```
用户：我怕辣
Claw：好的，我记住了，以后推荐菜时会避开辣的

用户：推荐一家餐厅
Claw：考虑到你怕辣，推荐一家清淡的江浙菜馆吧~
```

**场景 3：规则管理**
```
用户：/规则列表
Claw：当前有以下规则：
1. ID: xxx，触发: 推荐菜，动作: 避开辣的菜品，有效期至: 2026-07-15

用户：/规则清空
Claw：已清空所有规则
```

---

## 六、注意事项

1. **依赖检查**：确保 H2 数据库依赖已添加
2. **定时任务配置**：确保 Spring Boot 已启用 `@EnableScheduling`
3. **LLM 调用成本**：规则提取会调用 LLM，注意 token 消耗
4. **规则有效期**：默认 7 天，可根据需求调整
