package com.claw.llm;

import com.claw.llm.dto.ChatCompletionRequest;
import com.claw.llm.dto.ChatCompletionResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import okhttp3.*;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

/**
 * OkHttp 封装：调用 LLM Chat API
 * 统一 HTTP 客户端，与 AgentScope 同栈
 */
@Component
public class OpenAiHttpClient {

    private final OkHttpClient client;
    private final ObjectMapper objectMapper;
    private final String baseUrl;

    public OpenAiHttpClient(com.claw.config.LlmConfig llmConfig) {
        this.objectMapper = new ObjectMapper();
        this.baseUrl = llmConfig.getUrl();

        this.client = new OkHttpClient.Builder()
            .connectTimeout(llmConfig.getTimeout(), TimeUnit.MILLISECONDS)
            .readTimeout(llmConfig.getTimeout(), TimeUnit.MILLISECONDS)
            .writeTimeout(llmConfig.getTimeout(), TimeUnit.MILLISECONDS)
            .addInterceptor(new RetryInterceptor(3))
            .build();
    }

    public ChatCompletionResponse chat(String authHeader, ChatCompletionRequest request) throws IOException {
        String json = objectMapper.writeValueAsString(request);

        RequestBody body = RequestBody.create(json, MediaType.get("application/json; charset=utf-8"));
        Request httpRequest = new Request.Builder()
            .url(baseUrl + "/chat/completions")
            .header("Authorization", authHeader)
            .post(body)
            .build();

        try (Response response = client.newCall(httpRequest).execute()) {
            String responseBody = response.body() != null ? response.body().string() : "";

            if (!response.isSuccessful()) {
                throw new IOException("HTTP " + response.code() + ": " + responseBody);
            }

            return objectMapper.readValue(responseBody, ChatCompletionResponse.class);
        }
    }

    /**
     * 简单重试拦截器
     */
    private static class RetryInterceptor implements Interceptor {
        private final int maxRetries;

        RetryInterceptor(int maxRetries) {
            this.maxRetries = maxRetries;
        }

        @Override
        public Response intercept(Chain chain) throws IOException {
            IOException lastException = null;
            for (int i = 0; i <= maxRetries; i++) {
                try {
                    Response response = chain.proceed(chain.request());
                    if (response.isSuccessful() || i == maxRetries) {
                        return response;
                    }
                    // 5xx 错误才重试
                    if (response.code() < 500) {
                        return response;
                    }
                    response.close();
                } catch (IOException e) {
                    lastException = e;
                    if (i == maxRetries) throw e;
                }
                // 重试前等一等
                try {
                    Thread.sleep(1000L * (i + 1));
                } catch (InterruptedException ignored) {
                }
            }
            throw lastException;
        }
    }
}
