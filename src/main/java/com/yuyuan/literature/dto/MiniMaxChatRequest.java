package com.yuyuan.literature.dto;

import lombok.Data;

@Data
public class MiniMaxChatRequest {
    private String model;
    private String apiKey;
    private String prompt;
    private Integer maxTokens;
    private Double temperature;
}