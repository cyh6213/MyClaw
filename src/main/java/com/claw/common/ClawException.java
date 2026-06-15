package com.claw.common;

public class ClawException extends RuntimeException {
    public ClawException(String message) {
        super(message);
    }

    public ClawException(String message, Throwable cause) {
        super(message, cause);
    }
}
