package com.claw.cli;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 终端渲染器：负责所有输出格式
 * 使用 ANSI 颜色（Windows 10+ / PowerShell / Windows Terminal 均支持）
 */
public class CliRenderer {

    // ANSI 颜色常量
    private static final String RESET = "\u001B[0m";
    private static final String BOLD = "\u001B[1m";
    private static final String DIM = "\u001B[2m";
    private static final String CYAN = "\u001B[36m";
    private static final String GREEN = "\u001B[32m";
    private static final String YELLOW = "\u001B[33m";
    private static final String BLUE = "\u001B[34m";
    private static final String MAGENTA = "\u001B[35m";
    private static final String GRAY = "\u001B[90m";

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

    private static final String SEPARATOR = "\u001B[90m\u001B[2m" + "─".repeat(50) + RESET;

    public static void printHeader() {
        System.out.println();
        System.out.println(CYAN + BOLD + "  ╭──────────────────────────────────────────╮" + RESET);
        System.out.println(CYAN + BOLD + "  │          Claw — 个人聊天 AI Agent         │" + RESET);
        System.out.println(CYAN + BOLD + "  ╰──────────────────────────────────────────╯" + RESET);
        System.out.println(GRAY + DIM + "  💡 /exit 退出  |  /help 查看命令  |  /debug context 查上下文" + RESET);
        System.out.println(SEPARATOR);
        System.out.println();
    }

    public static void printSeparator() {
        System.out.println();
        System.out.println(SEPARATOR);
        System.out.println();
    }

    /** 输出用户消息 */
    public static void printUserPrompt() {
        String time = LocalDateTime.now().format(TIME_FMT);
        System.out.print(GRAY + time + RESET + " " + GREEN + BOLD + "●" + RESET + " ");
    }

    /** 输出 Claw 回复 */
    public static void printClawMessage(String message) {
        String time = LocalDateTime.now().format(TIME_FMT);
        System.out.println(GRAY + time + RESET + " " + BLUE + BOLD + "Claw" + RESET + "  " + message);
    }

    /** 输出 Claw 正在输入的提示 */
    public static void printThinking() {
        System.out.print(YELLOW + DIM + "  Claw 正在输入" + RESET);
        try {
            for (int i = 0; i < 3; i++) {
                System.out.print(YELLOW + DIM + "." + RESET);
                Thread.sleep(400);
            }
        } catch (InterruptedException ignored) {
        }
        System.out.print("\r" + " ".repeat(30) + "\r");
    }

    /** 输出系统消息 */
    public static void printSystem(String message) {
        System.out.println(MAGENTA + DIM + "  ⚡ " + message + RESET);
    }

    /** 输出错误消息 */
    public static void printError(String message) {
        System.out.println("\u001B[31m" + "  ✗ " + message + RESET);
    }

    /** 输出帮助信息 */
    public static void printHelp() {
        System.out.println();
        System.out.println(BOLD + "  可用命令：" + RESET);
        System.out.println(GRAY + "    /exit           退出对话" + RESET);
        System.out.println(GRAY + "    /help           显示此帮助" + RESET);
        System.out.println(GRAY + "    /debug context  查看 7 层上下文结构" + RESET);
        System.out.println();
    }
}
