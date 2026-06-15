package com.claw.cli;

/**
 * 输入适配器接口，支持本地 CLI 和后续 HTTP 等多种输入源
 */
public interface InputAdapter {

    /** 读取用户输入（阻塞等待） */
    String readInput();

    /** 向用户输出消息 */
    void output(String message);

    /** 适配器类型标识 */
    String type();
}
