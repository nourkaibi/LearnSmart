package com.learnsmart.ai.http;

import java.io.IOException;
import java.net.URI;
import java.util.Map;

/** Sends one HTTP POST request. Tests replace it with a fake that needs no network. */
public interface HttpTransport {
    HttpResult post(URI uri, Map<String, String> headers, String body)
            throws IOException, InterruptedException;
}
