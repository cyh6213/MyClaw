package com.claw.context;

import org.springframework.stereotype.Component;

/**
 * 用户画像缓存（第③层 Mental Model）
 * 阶段二：占位
 * 阶段四：由 Hindsight reflect 写入，ContextAssembler 读取
 */
@Component
public class MentalModelCache {

    private String mentalModel = "";

    /** 返回缓存的用户画像文本，无数据时返回空串 */
    public String get() {
        return mentalModel;
    }

    /** 写入 Reflect 结果 */
    public void set(String mentalModel) {
        this.mentalModel = mentalModel;
    }
}
