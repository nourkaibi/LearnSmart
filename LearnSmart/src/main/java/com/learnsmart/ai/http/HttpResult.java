package com.learnsmart.ai.http;

/** The status code and body of an HTTP response. */
public record HttpResult(int status, String body) {
    public boolean isSuccess() { return status >= 200 && status < 300; }
}
