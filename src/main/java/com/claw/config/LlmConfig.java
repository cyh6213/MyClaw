package com.claw.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * LLM 配置集中管理
 * 所有需要调用 AI 的模块（LLMProvider、AgentScope、Hindsight 等）都读这里
 * 改一处，全局生效
 */
@Data
@Component
@ConfigurationProperties(prefix = "openai.api")
public class LlmConfig {
    private String url;
    private String key;
    private String model;
    private int timeout = 30000;
}
