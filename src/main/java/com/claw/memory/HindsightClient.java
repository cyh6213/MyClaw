package com.claw.memory;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import okhttp3.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.concurrent.TimeUnit;

/**
 * Hindsight Docker 长期记忆客户端
 * 通过 Hindsight HTTP API 实现 retain / recall / reflect
 */
@Slf4j
@Component
public class HindsightClient {

    private final OkHttpClient client;
    private final ObjectMapper objectMapper;

    @Value("${hindsight.api.url:http://localhost:8888}")
    private String baseUrl;

    @Value("${hindsight.api.bank-id:claw}")
    private String bankId;

    private String memoryUrl;
    private String recallUrl;
    private String reflectUrl;

    public HindsightClient() {
        this.client = new OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(10, TimeUnit.SECONDS)
            .build();
        this.objectMapper = new ObjectMapper();
    }

    @PostConstruct
    public void init() {
        String bankUrl = baseUrl + "/v1/default/banks/" + bankId;
        this.memoryUrl = bankUrl + "/memories";
        this.recallUrl = bankUrl + "/memories/recall";
        this.reflectUrl = bankUrl + "/reflect";
        log.info("Hindsight 客户端已初始化: bank={}", bankId);
    }

    /** 存储本轮对话（每轮对话后调用） */
    public void retain(String userInput, String reply) {
        try {
            ObjectNode body = objectMapper.createObjectNode();
            body.put("async", false);

            ArrayNode items = body.putArray("items");
            String content = "[user] " + userInput + "\n[assistant] " + reply;
            ObjectNode item = items.addObject();
            item.put("content", content);
            item.put("context", "chat");
            item.put("document_id", "conv_" + System.currentTimeMillis());
            item.put("timestamp", Instant.now().toString());
            item.put("type", "experience");

            String json = objectMapper.writeValueAsString(body);
            Request req = new Request.Builder()
                .url(memoryUrl)
                .post(RequestBody.create(json, MediaType.get("application/json")))
                .build();

            try (Response resp = client.newCall(req).execute()) {
                if (!resp.isSuccessful()) {
                    String err = resp.body() != null ? resp.body().string() : "";
                    log.debug("Hindsight retain 失败: {} {}", resp.code(), err);
                }
            }
        } catch (Exception e) {
            log.debug("Hindsight retain 异常: {}", e.getMessage());
        }
    }

    /** 检索相关记忆（每轮对话前调用） */
    public String recall(String userInput) {
        try {
            ObjectNode body = objectMapper.createObjectNode();
            body.put("query", userInput);
            body.put("budget", "low");
            body.put("max_tokens", 1024);

            String json = objectMapper.writeValueAsString(body);
            Request req = new Request.Builder()
                .url(recallUrl)
                .post(RequestBody.create(json, MediaType.get("application/json")))
                .build();

            try (Response resp = client.newCall(req).execute()) {
                if (!resp.isSuccessful()) return "";
                String responseBody = resp.body() != null ? resp.body().string() : "";
                JsonNode root = objectMapper.readTree(responseBody);
                JsonNode results = root.get("results");
                if (results == null || !results.isArray() || results.isEmpty()) return "";

                StringBuilder sb = new StringBuilder("以下是相关的历史记忆：\n");
                for (JsonNode r : results) {
                    String text = r.get("text").asText();
                    if (text != null && !text.isEmpty()) {
                        sb.append("- ").append(text).append("\n");
                    }
                }
                return sb.toString();
            }
        } catch (Exception e) {
            log.debug("Hindsight recall 异常: {}", e.getMessage());
            return "";
        }
    }

    /** 生成用户画像总结（每天凌晨调用） */
    public String reflect() {
        try {
            ObjectNode body = objectMapper.createObjectNode();
            body.put("query", "总结这个用户的特点、偏好、习惯、性格");
            body.put("budget", "low");
            body.put("max_tokens", 2048);

            String json = objectMapper.writeValueAsString(body);
            Request req = new Request.Builder()
                .url(reflectUrl)
                .post(RequestBody.create(json, MediaType.get("application/json")))
                .build();

            try (Response resp = client.newCall(req).execute()) {
                if (!resp.isSuccessful()) return "";
                String responseBody = resp.body() != null ? resp.body().string() : "";
                JsonNode root = objectMapper.readTree(responseBody);
                String text = root.get("text").asText();
                return text != null ? text : "";
            }
        } catch (Exception e) {
            log.warn("Hindsight reflect 异常: {}", e.getMessage());
            return "";
        }
    }
}
