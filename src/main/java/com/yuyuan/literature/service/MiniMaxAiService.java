package com.yuyuan.literature.service;

import okhttp3.*;
import cn.hutool.core.io.IoUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.core.util.URLUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.DeserializationFeature;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Service
@Slf4j
public class MiniMaxAiService {

    private static final MediaType JSON = MediaType.parse("application/json; charset=utf-8");
    private static final String BASE_URL = "https://api.minimax.chat/v1";

    private final OkHttpClient httpClient;
    private final ObjectMapper objectMapper;
    private String systemPrompt;

    public MiniMaxAiService() {
        this.httpClient = new OkHttpClient.Builder()
                .connectTimeout(60, TimeUnit.SECONDS)
                .readTimeout(120, TimeUnit.SECONDS)
                .writeTimeout(60, TimeUnit.SECONDS)
                .build();
        this.objectMapper = new ObjectMapper();
        this.objectMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        loadSystemPrompt();
    }

    private void loadSystemPrompt() {
        try {
            ClassPathResource resource = new ClassPathResource("prompts/literature-guide-system-prompt.txt");
            InputStream inputStream = resource.getInputStream();
            this.systemPrompt = IoUtil.read(inputStream, StandardCharsets.UTF_8);
            log.info("System prompt loaded successfully, length: {}", this.systemPrompt.length());
        } catch (Exception e) {
            log.warn("Failed to load system prompt, using default: {}", e.getMessage());
            this.systemPrompt = "你是一位专业的学术文献评论家，请为用户提供文献综述。";
        }
    }

    public String classifyLiterature(String apiKey, String readingGuide) throws IOException {
        String model = "MiniMax-Text-01";
        Integer maxTokens = 2000;
        Double temperature = 0.3;

        String classificationPrompt;
        try {
            ClassPathResource resource = new ClassPathResource("prompts/literature-classification-system-prompt.txt");
            InputStream inputStream = resource.getInputStream();
            classificationPrompt = IoUtil.read(inputStream, StandardCharsets.UTF_8);
        } catch (Exception e) {
            log.warn("Failed to load classification prompt, using default");
            classificationPrompt = "请根据以下文献阅读指南，为文献生成分类和描述，返回JSON格式：{\"tags\":[],\"description\":\"\",\"category\":\"\"}";
        }

        List<MessagesBean> messages = new ArrayList<>();
        messages.add(new MessagesBean("system", classificationPrompt));
        messages.add(new MessagesBean("user", "文献阅读指南内容：\n" + readingGuide));

        ChatCompletionRequest request = new ChatCompletionRequest();
        request.setModel(model);
        request.setMessages(messages);
        request.setMaxTokens(maxTokens);
        request.setTemperature(temperature);
        request.setStream(false);

        String jsonBody = objectMapper.writeValueAsString(request);
        log.debug("Classification request body: {}", jsonBody);

        RequestBody body = RequestBody.create(jsonBody, JSON);
        Request httpRequest = new Request.Builder()
                .url(BASE_URL + "/text/chatcompletion_v2")
                .post(body)
                .addHeader("Content-Type", "application/json")
                .addHeader("Authorization", "Bearer " + apiKey)
                .build();

        try (Response response = httpClient.newCall(httpRequest).execute()) {
            if (!response.isSuccessful()) {
                String errorBody = response.body() != null ? response.body().string() : "Unknown error";
                log.error("Classification API response error: {}, body: {}", response.code(), errorBody);
                throw new IOException("API响应错误: " + response.code());
            }

            String respBody = response.body().string();
            log.debug("Classification response: {}", respBody);

            ChatCompletionResponse resp = objectMapper.readValue(respBody, ChatCompletionResponse.class);
            if (resp.getChoices() != null && !resp.getChoices().isEmpty()) {
                return resp.getChoices().get(0).getMessage().getContent();
            }
            throw new IOException("API返回结果为空");
        }
    }

    public String getSystemPrompt() {
        return systemPrompt;
    }

    public void generateLiteratureGuide(String apiKey, String userContent, String fileName, ApiCallback callback) {
        String model = "MiniMax-M2.7";
        Integer maxTokens = 8000;
        Double temperature = 0.7;

        try {
            List<MessagesBean> messages = new ArrayList<>();
            messages.add(new MessagesBean("system", systemPrompt));

            String userPrompt = StrUtil.isBlank(fileName)
                    ? "请分析以下文献内容，生成阅读指南和综述：\n\n" + userContent
                    : "请分析以下文献内容，生成阅读指南和综述。文献文件名：" + fileName + "\n\n" + userContent;
            messages.add(new MessagesBean("user", userPrompt));

            ChatCompletionRequest request = new ChatCompletionRequest();
            request.setModel(model);
            request.setMessages(messages);
            request.setMaxTokens(maxTokens);
            request.setTemperature(temperature);
            request.setStream(true);

            String jsonBody = objectMapper.writeValueAsString(request);
            log.debug("Request body: {}", jsonBody);

            RequestBody body = RequestBody.create(jsonBody, JSON);
        Request httpRequest = new Request.Builder()
                .url(BASE_URL + "/text/chatcompletion_v2")
                .post(body)
                .addHeader("Content-Type", "application/json")
                .addHeader("Authorization", "Bearer " + apiKey)
                .build();

            httpClient.newCall(httpRequest).enqueue(new Callback() {
                @Override
                public void onFailure(Call call, IOException e) {
                    log.error("MiniMax API call failed: {}", e.getMessage());
                    callback.onError("API调用失败: " + e.getMessage());
                }

                @Override
                public void onResponse(Call call, Response response) throws IOException {
                    if (!response.isSuccessful()) {
                        String errorBody = response.body() != null ? response.body().string() : "Unknown error";
                        log.error("API response error: {}, body: {}", response.code(), errorBody);
                        callback.onError("API响应错误: " + response.code() + ", " + errorBody);
                        return;
                    }

                    MediaType contentType = response.body().contentType();
                    String contentTypeStr = contentType != null ? contentType.toString() : "null";
                    log.info("Response contentType: {}, subtype: {}", contentType, contentTypeStr);

                    // Check if it's SSE
                    if (contentTypeStr.contains("text/event-stream")) {
                        processSSEStream(response.body().byteStream(), callback);
                    } else if (contentTypeStr.contains("application/json")) {
                        // Try to parse as non-streaming JSON response
                        String respBody = response.body().string();
                        log.info("Received JSON response, attempting to parse as non-streaming, body length: {}", respBody.length());
                        try {
                            ChatCompletionResponse resp = objectMapper.readValue(respBody, ChatCompletionResponse.class);
                            if (resp.getChoices() != null && !resp.getChoices().isEmpty()) {
                                MessageBean msg = resp.getChoices().get(0).getMessage();
                                if (msg != null && StrUtil.isNotBlank(msg.getContent())) {
                                    callback.onMessage(msg.getContent());
                                    callback.onComplete();
                                    return;
                                }
                            }
                            // If we got here, parsing succeeded but no content - might be an error response
                            log.warn("JSON response parsed but no content found. Body: {}", respBody.substring(0, Math.min(300, respBody.length())));
                        } catch (Exception e) {
                            log.error("Failed to parse JSON response: {}, body: {}", e.getMessage(), respBody.substring(0, Math.min(300, respBody.length())));
                        }
                        callback.onError("意外的响应格式: " + respBody.substring(0, Math.min(100, respBody.length())));
                    } else {
                        String respBody = response.body().string();
                        log.error("Unexpected content type: {}, body: {}", contentType, respBody.substring(0, Math.min(300, respBody.length())));
                        callback.onError("意外的响应格式: " + contentTypeStr);
                    }
                }
            });

        } catch (Exception e) {
            log.error("generateLiteratureGuide error: ", e);
            callback.onError("生成失败: " + e.getMessage());
        }
    }

    private void processSSEStream(InputStream inputStream, ApiCallback callback) {
        try {
            byte[] buffer = new byte[8192];
            int len;
            StringBuilder data = new StringBuilder();

            while ((len = inputStream.read(buffer)) != -1) {
                String chunk = new String(buffer, 0, len, StandardCharsets.UTF_8);
                data.append(chunk);
                log.debug("Received SSE chunk, length: {}, chunk preview: {}", len, chunk.substring(0, Math.min(200, chunk.length())));

                int newlineIndex;
                while ((newlineIndex = data.indexOf("\n")) != -1) {
                    String line = data.substring(0, newlineIndex).trim();
                    data.delete(0, newlineIndex + 1);

                    if (line.startsWith("data:")) {
                        line = line.substring(5).trim();
                    }

                    if (line.isEmpty() || line.equals("[DONE]")) {
                        continue;
                    }

                    try {
                        ChatCompletionResponse resp = objectMapper.readValue(line, ChatCompletionResponse.class);
                        if (resp.getChoices() != null && !resp.getChoices().isEmpty()) {
                            DeltaBean delta = resp.getChoices().get(0).getDelta();
                            String content = delta != null ? delta.getContent() : null;
                            if (StrUtil.isNotBlank(content)) {
                                callback.onMessage(content);
                            }
                        }
                    } catch (Exception e) {
                        log.warn("Failed to parse SSE line: {}, length: {}, error: {}", line, line.length(), e.getMessage());
                    }
                }
            }
            callback.onComplete();
        } catch (Exception e) {
            log.error("processSSEStream error: ", e);
            callback.onError("流式处理错误: " + e.getMessage());
        } finally {
            IoUtil.close(inputStream);
        }
    }

    public interface ApiCallback {
        void onMessage(String content);
        void onComplete();
        void onError(String error);
    }

    @Data
    public static class ChatCompletionRequest {
        private String model;
        private List<MessagesBean> messages;
        private Integer maxTokens;
        private Double temperature;
        private boolean stream;
    }

    @Data
    public static class MessagesBean {
        private String role;
        private String content;

        public MessagesBean() {}
        public MessagesBean(String role, String content) {
            this.role = role;
            this.content = content;
        }
    }

    @Data
    public static class ChatCompletionResponse {
        private String id;
        private String obj;
        private Long created;
        private String model;
        private List<ChoicesBean> choices;
    }

    @Data
    public static class ChoicesBean {
        private int index;
        private DeltaBean delta;
        private MessageBean message;
        private String finishReason;
    }

    @Data
    public static class DeltaBean {
        private String role;
        private String content;
    }

    @Data
    public static class MessageBean {
        private String role;
        private String content;
    }
}