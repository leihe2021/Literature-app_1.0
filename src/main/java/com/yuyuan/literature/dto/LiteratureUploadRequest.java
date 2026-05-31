package com.yuyuan.literature.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.springframework.web.multipart.MultipartFile;

@Data
public class LiteratureUploadRequest {

    @NotNull(message = "文件不能为空")
    private MultipartFile file;

    @NotBlank(message = "API密钥不能为空")
    private String apiKey;
}