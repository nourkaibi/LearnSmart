package com.learnsmart.ai;

/** Thrown when an AI provider is offline, times out, refuses a request or answers unreadably. */
public class AIUnavailableException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public AIUnavailableException(String message) { super(message); }

    public AIUnavailableException(String message, Throwable cause) { super(message, cause); }
}
