package com.claw.context;

import com.claw.common.Message;
import com.claw.memory.HindsightClient;
import com.claw.memory.SessionHistory;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Chat Loop 核心编排组件
 * 负责按固定顺序拼装 7 层上下文，发送给 LLM。
 *
 * 阶段二：骨架搭好，②③④⑤层为空占位
 * 阶段三~六：逐层填入真实数据
 */
@Component
@RequiredArgsConstructor
public class ContextAssembler {

    private static final String BASE_SYSTEM_PROMPT = """
        你是 Claw，一个友好的个人聊天助手。
        请用中文回复，语气自然亲切。
        """;

    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    // 以下为后续阶段注入的数据源
    private final LifeLineProvider lifeLineProvider;
    private final MentalModelCache mentalModelCache;
    private final HindsightClient hindsightClient;
    private final SessionHistory sessionHistory;

    /** 上次调用 assemble() 的时间，用于计算空闲间隔 */
    private LocalDateTime lastActivityTime = LocalDateTime.now();

    /**
     * 组装完整上下文消息列表
     */
    public List<Message> assemble(String userInput) {
        List<Message> messages = new ArrayList<>();

        // ① System Prompt（固定基底 + 时间信息）
        String timeSuffix = buildTimeSuffix();
        messages.add(Message.system(BASE_SYSTEM_PROMPT + "\n\n" + timeSuffix));

        // ② Persona + Life（阶段六实现）
        String lifeLine = lifeLineProvider.getLifeLine();
        if (lifeLine != null && !lifeLine.isEmpty()) {
            messages.add(Message.system(lifeLine));
        }

        // ③ Mental Model（阶段四实现）
        String mentalModel = mentalModelCache.get();
        if (mentalModel != null && !mentalModel.isEmpty()) {
            messages.add(Message.system(mentalModel));
        }

        // ④ Foresight Rules（阶段五实现）
        // 预留位置，等待接入 EverMemOS Foresight

        // ⑤ Hindsight Recall（阶段四实现）
        String recall = hindsightClient.recall(userInput);
        if (recall != null && !recall.isEmpty()) {
            messages.add(Message.user(recall));
        }

        // ⑥ 本轮用户输入
        if (userInput != null && !userInput.isEmpty()) {
            messages.add(Message.user(userInput));
        }

        // ⑦ Chat History
        List<Message> history = sessionHistory.getHistory();
        if (history != null) {
            messages.addAll(history);
        }

        // 更新活动时间
        lastActivityTime = LocalDateTime.now();

        return messages;
    }

    /** 生成时间后缀：当前时间 + 距上次活动间隔 */
    private String buildTimeSuffix() {
        LocalDateTime now = LocalDateTime.now();
        long minutesIdle = Duration.between(lastActivityTime, now).toMinutes();

        StringBuilder sb = new StringBuilder();
        sb.append("[当前时间: ").append(now.format(DT_FMT)).append("]");

        if (minutesIdle >= 1) {
            if (minutesIdle < 60) {
                sb.append("\n[上次消息: ").append(minutesIdle).append(" 分钟前]");
            } else if (minutesIdle < 1440) {
                sb.append("\n[上次消息: ").append(minutesIdle / 60).append(" 小时 ").append(minutesIdle % 60).append(" 分钟前]");
            } else {
                long days = minutesIdle / 1440;
                sb.append("\n[上次消息: ").append(days).append(" 天前]");
            }
        }
        // 间隔 < 1 分钟，不追加，LLM 知道是连续对话

        return sb.toString();
    }

    /**
     * 调试：打印当前上下文结构
     */
    public String debugInfo(String userInput) {
        StringBuilder sb = new StringBuilder();
        sb.append("╔═ ContextAssembler Debug ════════════════════\n");
        sb.append("║\n");

        // ①
        sb.append("║ ① System Prompt\n");
        sb.append("║   固定基底 + 时间信息\n");
        sb.append("║   时间: ").append(buildTimeSuffix().replace("\n", "\n║          ")).append("\n");
        sb.append("║   状态: 非空 ✅\n");

        // ②
        sb.append("║\n║ ② Persona + Life\n");
        String lifeLine = lifeLineProvider.getLifeLine();
        sb.append("║   状态: ").append((lifeLine != null && !lifeLine.isEmpty()) ? "非空 ✅" : "空（阶段六实现）\n");

        // ③
        sb.append("║\n║ ③ Mental Model\n");
        String mentalModel = mentalModelCache.get();
        sb.append("║   状态: ").append((mentalModel != null && !mentalModel.isEmpty()) ? "非空 ✅" : "空（阶段四实现）\n");

        // ④
        sb.append("║\n║ ④ Foresight Rules\n");
        sb.append("║   状态: 空（阶段五实现，预留接入 EverMemOS Foresight）\n");

        // ⑤
        sb.append("║\n║ ⑤ Hindsight Recall\n");
        String recall = hindsightClient.recall(userInput);
        sb.append("║   状态: ").append((recall != null && !recall.isEmpty()) ? "非空 ✅" : "空（阶段四实现）\n");

        // ⑥
        sb.append("║\n║ ⑥ 本轮输入\n");
        sb.append("║   ").append(userInput).append("\n");

        // ⑦
        sb.append("║\n║ ⑦ Chat History\n");
        List<Message> history = sessionHistory.getHistory();
        if (history != null && !history.isEmpty()) {
            sb.append("║   共 ").append(history.size()).append(" 条消息\n");
            for (int i = 0; i < Math.min(history.size(), 6); i++) {
                Message msg = history.get(i);
                String preview = msg.getContent().length() > 40
                    ? msg.getContent().substring(0, 40) + "..."
                    : msg.getContent();
                sb.append("║   [").append(msg.getRole()).append("] ").append(preview).append("\n");
            }
            if (history.size() > 6) {
                sb.append("║   ... 还有 ").append(history.size() - 6).append(" 条\n");
            }
        } else {
            sb.append("║   空\n");
        }

        sb.append("║\n");
        sb.append("╚═══════════════════════════════════════════════");
        return sb.toString();
    }
}
