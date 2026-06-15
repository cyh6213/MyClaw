package com.claw.context;

import org.springframework.stereotype.Component;

/**
 * 人格生活线提供者
 * 阶段二：返回空字符串（占位）
 * 阶段六：从 H2 表 agent_life 读取人格和生活计划
 */
@Component
public class LifeLineProvider {

    public String getLifeLine() {
        return "";
    }
}
