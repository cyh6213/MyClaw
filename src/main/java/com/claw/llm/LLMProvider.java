package com.claw.llm;

import com.claw.common.Message;

import java.util.List;

/**
 * LLM 提供者抽象接口，预留多模型切换能力
 */
public interface LLMProvider {

    /** 发送消息列表，返回模型回复 */
    String chat(List<Message> messages) throws Exception;

    /** 提供者标识 */
    String name();
}
