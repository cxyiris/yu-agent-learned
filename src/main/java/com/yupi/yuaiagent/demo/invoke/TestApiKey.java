package com.yupi.yuaiagent.demo.invoke;

public final class TestApiKey {

    private TestApiKey() {
    }

    public static String getApiKey() {
        String apiKey = System.getenv("DASHSCOPE_API_KEY");
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException("Missing DASHSCOPE_API_KEY environment variable.");
        }
        return apiKey;
    }
}
