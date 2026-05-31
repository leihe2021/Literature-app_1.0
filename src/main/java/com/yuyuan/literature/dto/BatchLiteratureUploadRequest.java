package com.yuyuan.literature.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Data
public class BatchLiteratureUploadRequest {

    @NotEmpty(message = "文件列表不能为空")
    @Size(max = 30, message = "批量上传一次最多30个文件")
    private List<MultipartFile> files;

    @NotBlank(message = "API密钥不能为空")
    private String apiKey;
}