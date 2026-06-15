package com.claw.memory;

import com.claw.common.Message;
import org.springframework.stereotype.Component;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

/**
 * 短期记忆（第⑦层）
 * 滑动窗口：保留最近 N 条消息，超出自动丢弃最早的消息
 * 不做任何压缩，压缩交给长期记忆（Hindsight）
 */
@Component
public class SessionHistory {

    /** 最多保留的消息条数 */
    private static final int MAX_SIZE = 100;

    private final ArrayDeque<Message> history = new ArrayDeque<>();

    public void add(Message message) {
        if (history.size() >= MAX_SIZE) {
            history.pollFirst();
        }
        history.addLast(message);
    }

    public List<Message> getHistory() {
        return new ArrayList<>(history);
    }

    public void clear() {
        history.clear();
    }
}
