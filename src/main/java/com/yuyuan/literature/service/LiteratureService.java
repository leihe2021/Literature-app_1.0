package com.yuyuan.literature.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.yuyuan.literature.common.request.PageResult;
import com.yuyuan.literature.dto.LiteratureQueryRequest;
import com.yuyuan.literature.entity.Literature;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

public interface LiteratureService extends IService<Literature> {

    Literature uploadLiterature(MultipartFile file, String apiKey);

    void generateReadingGuide(Long literatureId, String apiKey);

    void generateClassification(Long literatureId, String apiKey);

    PageResult<Literature> queryPage(LiteratureQueryRequest request);

    Map<String, Long> getStatusCounts();

    CompletableFuture<Literature> uploadLiteratureAsync(MultipartFile file, String apiKey);

    List<CompletableFuture<Literature>> batchUploadLiterature(List<MultipartFile> files, String apiKey);
}
