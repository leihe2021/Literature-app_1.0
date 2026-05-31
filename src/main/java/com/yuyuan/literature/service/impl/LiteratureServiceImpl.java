package com.yuyuan.literature.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yuyuan.literature.common.request.PageResult;
import com.yuyuan.literature.dto.ClassificationResponse;
import com.yuyuan.literature.dto.LiteratureQueryRequest;
import com.yuyuan.literature.entity.Literature;
import com.yuyuan.literature.mapper.LiteratureMapper;
import com.yuyuan.literature.service.FileProcessingService;
import com.yuyuan.literature.service.LiteratureService;
import com.yuyuan.literature.service.MiniMaxAiService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;

@Service
@RequiredArgsConstructor
@Slf4j
public class LiteratureServiceImpl extends ServiceImpl<LiteratureMapper, Literature> implements LiteratureService {

    private final FileProcessingService fileProcessingService;
    private final MiniMaxAiService miniMaxAiService;
    private final ObjectMapper objectMapper;

    @Value("${literature.file.upload-path}")
    private String uploadPath;

    @Override
    public Literature uploadLiterature(MultipartFile file, String apiKey) {
        try {
            String originalName = file.getOriginalFilename();
            if (originalName == null || originalName.isEmpty()) {
                throw new RuntimeException("file name is empty");
            }

            String extension = getFileExtension(originalName);
            String uuid = UUID.randomUUID().toString().replace("-", "");
            String storedFileName = uuid + "." + extension;

            Path uploadDir = Paths.get(uploadPath);
            if (!Files.exists(uploadDir)) {
                Files.createDirectories(uploadDir);
            }

            Path filePath = uploadDir.resolve(storedFileName);
            Files.copy(file.getInputStream(), filePath);

            String content = fileProcessingService.extractContent(file);

            Literature literature = new Literature();
            literature.setOriginalName(originalName);
            literature.setFilePath(filePath.toString());
            literature.setFileSize(file.getSize());
            literature.setFileType(extension);
            literature.setContentLength((long) content.length());
            literature.setStatus(0);

            this.save(literature);

            // 只有提供 API Key 时才异步生成阅读指南
            if (apiKey != null && !apiKey.trim().isEmpty()) {
                CompletableFuture.runAsync(() -> {
                    try {
                        generateReadingGuide(literature.getId(), apiKey);
                    } catch (Exception e) {
                        log.error("async generate reading guide failed, literatureId: {}", literature.getId(), e);
                    }
                }, Executors.newSingleThreadExecutor());
            }

            return literature;
        } catch (IOException e) {
            log.error("file upload failed", e);
            throw new RuntimeException("file upload failed: " + e.getMessage());
        }
    }

    @Override
    public void generateReadingGuide(Long literatureId, String apiKey) {
        Literature literature = this.getById(literatureId);
        if (literature == null) {
            throw new RuntimeException("literature not found");
        }

        try {
            String content = fileProcessingService.extractContent(new File(literature.getFilePath()));

            StringBuilder fullContent = new StringBuilder();
            miniMaxAiService.generateLiteratureGuide(apiKey, content, literature.getOriginalName(),
                new MiniMaxAiService.ApiCallback() {
                    @Override
                    public void onMessage(String content) {
                        fullContent.append(content);
                    }

                    @Override
                    public void onComplete() {
                        literature.setReadingGuide(fullContent.toString());
                        literature.setStatus(1);
                        LiteratureServiceImpl.this.updateById(literature);
                        log.info("reading guide generated, literatureId: {}", literatureId);
                    }

                    @Override
                    public void onError(String error) {
                        literature.setStatus(-1);
                        literature.setReadingGuide("generation failed: " + error);
                        LiteratureServiceImpl.this.updateById(literature);
                        log.error("reading guide generation failed, literatureId: {}", literatureId, error);
                    }
                });
        } catch (IOException e) {
            log.error("read literature content failed, literatureId: {}", literatureId, e);
            throw new RuntimeException("read literature content failed: " + e.getMessage());
        }
    }

    @Override
    public void generateClassification(Long literatureId, String apiKey) {
        Literature literature = this.getById(literatureId);
        if (literature == null) {
            throw new RuntimeException("literature not found");
        }

        String readingGuide = literature.getReadingGuide();
        if (readingGuide == null || readingGuide.isEmpty()) {
            throw new RuntimeException("please generate reading guide first");
        }

        try {
            String classificationJson = miniMaxAiService.classifyLiterature(apiKey, readingGuide);
            ClassificationResponse classification = objectMapper.readValue(classificationJson, ClassificationResponse.class);

            literature.setTags(String.join(",", classification.getTags()));
            literature.setDescription(classification.getDescription());
            this.updateById(literature);
        } catch (Exception e) {
            log.error("generate classification failed, literatureId: {}", literatureId, e);
            throw new RuntimeException("generate classification failed: " + e.getMessage());
        }
    }

    @Override
    public PageResult<Literature> queryPage(LiteratureQueryRequest request) {
        int pageNum = request.getPageNum() != null ? request.getPageNum() : 1;
        int pageSize = request.getPageSize() != null ? request.getPageSize() : 10;

        LambdaQueryWrapper<Literature> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(request.getId() != null, Literature::getId, request.getId())
                .like(request.getKeyword() != null && !request.getKeyword().isEmpty(),
                        Literature::getOriginalName, request.getKeyword());

        // Handle status filter - convert string to integer
        if (request.getStatus() != null && !request.getStatus().isEmpty()) {
            Integer statusValue = switch (request.getStatus()) {
                case "pending" -> 0;
                case "completed" -> 1;
                case "failed" -> -1;
                default -> null;
            };
            if (statusValue != null) {
                wrapper.eq(Literature::getStatus, statusValue);
            }
        }

        wrapper.eq(request.getFileType() != null && !request.getFileType().isEmpty(), Literature::getFileType, request.getFileType())
                .orderByDesc(Literature::getCreateTime);

        Page<Literature> page = new Page<>(pageNum, pageSize);
        Page<Literature> result = this.page(page, wrapper);

        return new PageResult<>(result.getTotal(), result.getRecords());
    }

    @Override
    public java.util.Map<String, Long> getStatusCounts() {
        java.util.Map<String, Long> counts = new java.util.HashMap<>();
        counts.put("total", this.count());
        counts.put("pending", this.lambdaQuery().eq(Literature::getStatus, 0).count());
        counts.put("completed", this.lambdaQuery().eq(Literature::getStatus, 1).count());
        counts.put("failed", this.lambdaQuery().eq(Literature::getStatus, -1).count());
        return counts;
    }

    @Override
    public CompletableFuture<Literature> uploadLiteratureAsync(MultipartFile file, String apiKey) {
        return CompletableFuture.supplyAsync(() -> uploadLiterature(file, apiKey));
    }

    @Override
    public List<CompletableFuture<Literature>> batchUploadLiterature(List<MultipartFile> files, String apiKey) {
        return files.stream()
                .map(file -> CompletableFuture.supplyAsync(() -> uploadLiterature(file, apiKey)))
                .toList();
    }

    private String getFileExtension(String fileName) {
        if (fileName == null || fileName.isEmpty()) {
            return "";
        }
        int lastDotIndex = fileName.lastIndexOf('.');
        if (lastDotIndex == -1 || lastDotIndex == fileName.length() - 1) {
            return "";
        }
        return fileName.substring(lastDotIndex + 1).toLowerCase();
    }
}