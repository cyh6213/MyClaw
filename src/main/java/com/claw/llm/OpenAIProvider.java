package com.claw.llm;

import com.claw.common.ClawException;
import com.claw.common.Message;
import com.claw.config.LlmConfig;
import com.claw.llm.dto.ChatCompletionRequest;
import com.claw.llm.dto.ChatCompletionResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class OpenAIProvider implements LLMProvider {

    private final OpenAiHttpClient httpClient;
    private final LlmConfig llmConfig;

    @Override
    public String chat(List<Message> messages) throws Exception {
        ChatCompletionRequest request = ChatCompletionRequest.builder()
            .model(llmConfig.getModel())
            .messages(messages)
            .temperature(0.85)
            .maxTokens(2048)
            .build();

        try {
            String auth = "Bearer " + llmConfig.getKey();
            ChatCompletionResponse response = httpClient.chat(auth, request);

            if (response.getChoices() == null || response.getChoices().isEmpty()) {
                throw new ClawException("模型返回空结果（无 choices）");
            }

            String content = response.getChoices().get(0).getMessage().getContent();
            if (content == null || content.isBlank()) {
                log.debug("模型返回了空白内容，重试一次");
                response = httpClient.chat(auth, request);
                if (response.getChoices() == null || response.getChoices().isEmpty()) {
                    throw new ClawException("模型返回空结果（重试后仍无 choices）");
                }
                content = response.getChoices().get(0).getMessage().getContent();
                if (content == null || content.isBlank()) {
                    log.debug("模型连续两次返回空白内容");
                    return "嗯，你继续说，我在听 ~";
                }
            }
            return content;

        } catch (IOException e) {
            String msg = e.getMessage();
            log.error("LLM API 调用失败: {}", msg, e);

            if (msg.contains("401") || msg.contains("403")) {
                throw new ClawException("API Key 无效，请检查 LLM 配置", e);
            } else if (msg.contains("429")) {
                throw new ClawException("请求过于频繁，请稍后再试", e);
            } else if (msg.contains("500") || msg.contains("502") || msg.contains("503")) {
                throw new ClawException("模型服务暂时不可用", e);
            } else if (msg.contains("timeout") || msg.contains("timed out")) {
                throw new ClawException("请求超时，请检查网络或增大 timeout 配置", e);
            } else {
                throw new ClawException("网络异常，请检查连接", e);
            }
        }
    }

    @Override
    public String name() {
        return "openai";
    }
}
