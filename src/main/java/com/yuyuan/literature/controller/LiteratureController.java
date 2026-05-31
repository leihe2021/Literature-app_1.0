package com.yuyuan.literature.controller;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.URLUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yuyuan.literature.common.request.PageResult;
import com.yuyuan.literature.common.result.Result;
import com.yuyuan.literature.dto.LiteratureAnalysisRequest;
import com.yuyuan.literature.dto.LiteratureQueryRequest;
import com.yuyuan.literature.entity.Literature;
import com.yuyuan.literature.service.FileProcessingService;
import com.yuyuan.literature.service.LiteratureService;
import com.yuyuan.literature.service.MiniMaxAiService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import reactor.core.publisher.Flux;
import reactor.core.scheduler.Schedulers;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

@RestController
@RequestMapping("/literature")
@RequiredArgsConstructor
@Tag(name = "文献管理", description = "文献管理相关接口")
@Slf4j
public class LiteratureController {

    private final MiniMaxAiService miniMaxAiService;
    private final FileProcessingService fileProcessingService;
    private final LiteratureService literatureService;
    private final ObjectMapper objectMapper;

    @Value("${literature.file.upload-path}")
    private String uploadPath;

    @GetMapping("/health")
    @Operation(summary = "健康检查", description = "检查服务是否正常运行")
    public Result<String> health() {
        return Result.ok("文献管理服务运行正常");
    }

    @GetMapping("/status/counts")
    @Operation(summary = "获取文献状态统计", description = "获取各状态文献数量")
    public Result<Map<String, Long>> getStatusCounts() {
        return Result.ok(literatureService.getStatusCounts());
    }

    @PostMapping("/upload")
    @Operation(summary = "上传文献", description = "上传文献并保存到数据库")
    public Result<Literature> uploadLiterature(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "apiKey", required = false) String apiKey) {
        log.info("Received upload request, file: {}, size: {}", file.getOriginalFilename(), file.getSize());
        Literature literature = literatureService.uploadLiterature(file, apiKey);
        return Result.ok(literature);
    }

    @PostMapping("/batch-upload")
    @Operation(summary = "批量上传文献", description = "批量上传文献（最多30个），SSE实时返回每个文件处理结果")
    public Flux<String> batchUploadLiterature(
            @RequestParam("files") List<MultipartFile> files,
            @RequestParam(value = "apiKey", required = false) String apiKey) {

        log.info("Received batch upload request, file count: {}", files.size());

        if (files.size() > 30) {
            return Flux.just("data: [ERROR] 批量上传一次最多30个文件\n\n");
        }

        return Flux.<String>create(emitter -> {
            List<CompletableFuture<Literature>> futures = literatureService.batchUploadLiterature(files, apiKey);

            for (int i = 0; i < futures.size(); i++) {
                CompletableFuture<Literature> future = futures.get(i);
                String fileName = files.get(i).getOriginalFilename();

                try {
                    Literature literature = future.join();
                    String json = objectMapper.writeValueAsString(literature);
                    emitter.next("data: {\"status\":\"success\",\"fileName\":\"" + fileName + "\",\"data\":" + json + "}\n\n");
                } catch (Exception e) {
                    log.error("Failed to upload file: {}", fileName, e);
                    emitter.next("data: {\"status\":\"error\",\"fileName\":\"" + fileName + "\",\"message\":\"" + e.getMessage() + "\"}\n\n");
                }
            }

            emitter.next("data: [DONE]\n\n");
            emitter.complete();
        }).subscribeOn(Schedulers.boundedElastic());
    }

    @GetMapping("/download/{id}")
    @Operation(summary = "下载文献", description = "根据文献ID下载对应文件")
    public void downloadLiterature(@PathVariable("id") Long id, HttpServletResponse response) {
        log.info("Received download request for literature id: {}", id);

        Literature literature = literatureService.getById(id);
        if (literature == null) {
            throw new RuntimeException("文献不存在");
        }

        // 构建完整文件路径 - 处理相对路径和绝对路径
        String storedPath = literature.getFilePath();
        File file;
        if (storedPath.startsWith("./") || storedPath.startsWith(".\\")) {
            // 相对路径 - 相对于工作目录
            file = new File(storedPath);
        } else if (storedPath.startsWith("/") || storedPath.matches("^[a-zA-Z]:.*")) {
            // 绝对路径
            file = new File(storedPath);
        } else {
            // 相对于上传目录
            file = new File(uploadPath, storedPath);
        }
        if (!file.exists()) {
            log.error("File not found: {}", file.getAbsolutePath());
            throw new RuntimeException("文件不存在");
        }

        String fileName = URLUtil.encode(literature.getOriginalName(), StandardCharsets.UTF_8);

        response.setHeader(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + fileName + "\"");
        response.setHeader(HttpHeaders.CONTENT_LENGTH, String.valueOf(literature.getFileSize()));
        response.setContentType("application/pdf");

        try {
            FileUtil.writeToStream(file, response.getOutputStream());
        } catch (IOException e) {
            log.error("Failed to write file to response", e);
            throw new RuntimeException("文件预览失败");
        }
    }

    @GetMapping("/guide/download/{id}")
    @Operation(summary = "下载阅读指南", description = "下载文献的阅读指南为Markdown格式")
    public void downloadGuide(@PathVariable("id") Long id, HttpServletResponse response) {
        log.info("Received download guide request for literature id: {}", id);

        Literature literature = literatureService.getById(id);
        if (literature == null) {
            throw new RuntimeException("文献不存在");
        }

        if (literature.getReadingGuide() == null || literature.getReadingGuide().isEmpty()) {
            throw new RuntimeException("该文献暂无阅读指南");
        }

        // 生成文件名：原文件名 + _阅读指南.md
        String originalName = literature.getOriginalName();
        String baseName = originalName.replaceAll("\\.[^.]+$", ""); // 去掉扩展名
        String guideFileName = baseName + "_阅读指南.md";
        String encodedFileName = URLUtil.encode(guideFileName, StandardCharsets.UTF_8);

        response.setHeader(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + encodedFileName + "\"");
        response.setContentType("text/markdown;charset=UTF-8");

        try {
            response.getWriter().write(literature.getReadingGuide());
        } catch (IOException e) {
            log.error("Failed to write guide to response", e);
            throw new RuntimeException("阅读指南下载失败");
        }
    }

    @GetMapping("/guide/{id}")
    @Operation(summary = "生成阅读指南", description = "为指定文献生成AI阅读指南（SSE流式返回），完成后自动生成分类")
    public Flux<String> generateReadingGuide(
            @PathVariable("id") Long id,
            @RequestParam("apiKey") String apiKey) {

        log.info("Received generate guide request for literature id: {}", id);

        return Flux.<String>create(emitter -> {
            StringBuilder fullContent = new StringBuilder();  // Collect all content

            try {
                // Get literature to access file path
                Literature literature = literatureService.getById(id);
                if (literature == null) {
                    emitter.next("data: [ERROR] 文献不存在\n\n");
                    emitter.complete();
                    return;
                }

                // Extract content from file
                String content = fileProcessingService.extractContent(new File(literature.getFilePath()));
                log.info("Starting guide generation for literature id: {}, content length: {}", id, content.length());

                // Stream AI response directly to client
                miniMaxAiService.generateLiteratureGuide(apiKey, content, literature.getOriginalName(),
                        new MiniMaxAiService.ApiCallback() {
                            @Override
                            public void onMessage(String content) {
                                log.debug("SSE message received, length: {}", content.length());
                                fullContent.append(content);  // Save content
                                // Use exact format matching EventSource protocol
                                emitter.next("data: " + content + "\n\n");
                            }

                            @Override
                            public void onComplete() {
                                log.info("Guide generation completed for literature id: {}, total content length: {}", id, fullContent.length());
                                // Save reading guide to database
                                if (fullContent.length() > 0) {
                                    literature.setReadingGuide(fullContent.toString());
                                    literature.setStatus(1);
                                    literatureService.updateById(literature);
                                    log.info("Reading guide saved to database for literature id: {}", id);
                                }
                                // Send [DONE] message to signal completion
                                emitter.next("data: [DONE]\n\n");
                                // Small delay then complete
                                try {
                                    Thread.sleep(100);
                                } catch (InterruptedException e) {
                                    // ignore
                                }
                                emitter.complete();
                            }

                            @Override
                            public void onError(String error) {
                                log.error("Guide generation failed for literature id: {}, error: {}", id, error);
                                // Save error to database
                                literature.setStatus(-1);
                                literature.setReadingGuide("generation failed: " + error);
                                literatureService.updateById(literature);
                                emitter.next("data: [ERROR] " + error + "\n\n");
                                emitter.complete();
                            }
                        });
            } catch (Exception e) {
                log.error("Failed to start guide generation", e);
                emitter.next("data: [ERROR] " + e.getMessage() + "\n\n");
                emitter.complete();
            }
        });
    }

    @PostMapping("/classify/{id}")
    @Operation(summary = "生成分类", description = "为指定文献生成分类和描述")
    public Result<Void> classifyLiterature(
            @PathVariable("id") Long id,
            @RequestParam("apiKey") String apiKey) {
        log.info("Received classify request for literature id: {}", id);
        literatureService.generateClassification(id, apiKey);
        return Result.ok();
    }

    @GetMapping("/{id}")
    @Operation(summary = "获取文献详情", description = "根据ID获取文献详情")
    public Result<Literature> getLiterature(@PathVariable("id") Long id) {
        Literature literature = literatureService.getById(id);
        return Result.ok(literature);
    }

    @PutMapping("/{id}/tags")
    @Operation(summary = "更新文献标签", description = "更新指定文献的标签")
    public Result<Void> updateLiteratureTags(@PathVariable("id") Long id, @RequestBody java.util.Map<String, String> request) {
        Literature literature = literatureService.getById(id);
        if (literature == null) {
            throw new RuntimeException("文献不存在");
        }
        literature.setTags(request.get("tags"));
        literatureService.updateById(literature);
        return Result.ok();
    }

    @PostMapping("/remove/{id}")
    @Operation(summary = "删除文献", description = "根据ID删除文献")
    public Result<Void> deleteById(@PathVariable("id") Long id) {
        literatureService.removeById(id);
        return Result.ok();
    }

    @GetMapping("/page")
    @Operation(summary = "分页查询文献", description = "支持关键词、标签、文件类型、状态等多条件查询")
    public Result<PageResult<Literature>> queryPage(LiteratureQueryRequest request) {
        log.info("Received page query request: {}", request);
        PageResult<Literature> result = literatureService.queryPage(request);
        return Result.ok(result);
    }

    @PostMapping("/analyze")
    @Operation(summary = "分析文献(不保存)", description = "上传文献并生成AI阅读指南（SSE流式返回），不保存到数据库")
    public Flux<String> analyzeLiterature(
            @RequestParam("file") MultipartFile file,
            @RequestParam("apiKey") String apiKey) {

        log.info("Received analyze request, file: {}, size: {}", file.getOriginalFilename(), file.getSize());

        try {
            String content = fileProcessingService.extractContent(file);
            String fileName = file.getOriginalFilename();

            return Flux.<String>create(emitter -> {
                miniMaxAiService.generateLiteratureGuide(apiKey, content, fileName,
                        new MiniMaxAiService.ApiCallback() {
                            @Override
                            public void onMessage(String content) {
                                emitter.next("data: " + content + "\n\n");
                            }

                            @Override
                            public void onComplete() {
                                emitter.next("data: [DONE]\n\n");
                                emitter.complete();
                            }

                            @Override
                            public void onError(String error) {
                                emitter.next("data: [ERROR] " + error + "\n\n");
                                emitter.complete();
                            }
                        });
            }).subscribeOn(Schedulers.boundedElastic());

        } catch (IOException e) {
            log.error("Failed to process file: {}", e.getMessage());
            return Flux.just("data: [ERROR] 文件处理失败: " + e.getMessage() + "\n\n");
        }
    }

    @PostMapping("/analyze/text")
    @Operation(summary = "分析文本(不保存)", description = "直接提交文本内容生成AI阅读指南（SSE流式返回），不保存到数据库")
    public Flux<String> analyzeText(@Valid @RequestBody LiteratureAnalysisRequest request) {
        log.info("Received text analyze request, content length: {}", request.getContent().length());

        return Flux.<String>create(emitter -> {
            miniMaxAiService.generateLiteratureGuide(
                    request.getApiKey(),
                    request.getContent(),
                    request.getFileName(),
                    new MiniMaxAiService.ApiCallback() {
                        @Override
                        public void onMessage(String content) {
                            emitter.next("data: " + content + "\n\n");
                        }

                        @Override
                        public void onComplete() {
                            emitter.next("data: [DONE]\n\n");
                            emitter.complete();
                        }

                        @Override
                        public void onError(String error) {
                            emitter.next("data: [ERROR] " + error + "\n\n");
                            emitter.complete();
                        }
                    });
        }).subscribeOn(Schedulers.boundedElastic());
    }
}