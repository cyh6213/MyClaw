package com.claw.cli;

import com.claw.common.Message;
import com.claw.context.ContextAssembler;
import com.claw.context.MentalModelCache;
import com.claw.llm.LLMProvider;
import com.claw.memory.HindsightClient;
import com.claw.memory.SessionHistory;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Chat 主循环（阶段四版本）
 * 用户输入 → Hindsight recall → ContextAssembler.assemble() → LLM → 输出 → Hindsight retain
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CliRunner implements CommandLineRunner {

    private final InputAdapter inputAdapter;
    private final LLMProvider llmProvider;
    private final ContextAssembler contextAssembler;
    private final SessionHistory sessionHistory;
    private final HindsightClient hindsightClient;
    private final MentalModelCache mentalModelCache;

    private boolean firstInteraction = true;

    @Override
    public void run(String... args) {
        CliRenderer.printHeader();
        CliRenderer.printClawMessage("你好！我是 Claw，随时可以聊点什么 ~");

        while (true) {
            CliRenderer.printUserPrompt();
            String userInput = inputAdapter.readInput();

            if (userInput.startsWith("/")) {
                boolean shouldExit = handleCommand(userInput);
                if (shouldExit) break;
                continue;
            }

            if (userInput.isEmpty()) continue;

            if (!firstInteraction) {
                CliRenderer.printSeparator();
            }
            firstInteraction = false;

            CliRenderer.printThinking();

            try {
                // 对话前：Hindsight recall 检索相关记忆（拼入第⑤层）
                hindsightClient.recall(userInput);

                List<Message> messages = contextAssembler.assemble(userInput);

                String reply = llmProvider.chat(messages);

                CliRenderer.printClawMessage(reply);

                // 存储本轮对话到第⑦层
                sessionHistory.add(Message.user(userInput));
                sessionHistory.add(Message.assistant(reply));

                // 对话后：Hindsight retain 存储长期记忆
                hindsightClient.retain(userInput, reply);

            } catch (Exception e) {
                CliRenderer.printError("出了点问题：" + e.getMessage());
                log.error("LLM 调用失败", e);
            }
        }
    }

    /**
     * 每天凌晨 2 点：Hindsight reflect 生成用户画像
     * 结果写入第③层 Mental Model 缓存
     */
    @Scheduled(cron = "0 0 2 * * ?")
    public void scheduledReflect() {
        log.info("开始每日 Reflect...");
        String mentalModel = hindsightClient.reflect();
        if (mentalModel != null && !mentalModel.isEmpty()) {
            mentalModelCache.set(mentalModel);
            log.info("Reflect 完成，Mental Model 已更新");
        } else {
            log.warn("Reflect 返回为空");
        }
    }

    /** 返回 true 表示退出循环 */
    private boolean handleCommand(String command) {
        switch (command.toLowerCase()) {
            case "/exit":
                CliRenderer.printSeparator();
                CliRenderer.printClawMessage("再见！下次聊 ~");
                return true;

            case "/help":
                CliRenderer.printHelp();
                return false;

            case "/debug context":
                String debugInfo = contextAssembler.debugInfo("(debug 命令)");
                CliRenderer.printSeparator();
                System.out.println(debugInfo);
                System.out.println();
                return false;

            default:
                CliRenderer.printError("未知命令：" + command + "，输入 /help 查看可用命令");
                return false;
        }
    }
}
