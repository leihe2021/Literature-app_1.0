package com.yuyuan.literature.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class LiteratureAnalysisRequest {

    @NotBlank(message = "文献内容不能为空")
    private String content;

    @NotBlank(message = "API密钥不能为空")
    private String apiKey;

    private String fileName;

    private Integer maxTokens;

    private Double temperature;
}