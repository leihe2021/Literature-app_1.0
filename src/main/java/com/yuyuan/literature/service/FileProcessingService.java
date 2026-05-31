package com.yuyuan.literature.service;

import cn.hutool.core.io.IoUtil;
import cn.hutool.core.util.StrUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.hwpf.HWPFDocument;
import org.apache.poi.hwpf.extractor.WordExtractor;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.commonmark.parser.Parser;
import org.commonmark.renderer.text.TextContentRenderer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;

@Service
@Slf4j
public class FileProcessingService {

    private static final List<String> ALLOWED_EXTENSIONS = Arrays.asList(
            "pdf", "doc", "docx", "md", "markdown"
    );

    @Value("${literature.file.max-file-size:30MB}")
    private String maxFileSize;

    public String extractContent(MultipartFile file) throws IOException {
        String fileName = file.getOriginalFilename();
        if (StrUtil.isBlank(fileName)) {
            throw new IOException("文件名为空");
        }

        String extension = getFileExtension(fileName).toLowerCase();
        validateFileExtension(extension);

        return switch (extension) {
            case "pdf" -> extractPdfContent(file.getInputStream());
            case "doc" -> extractDocContent(file.getInputStream());
            case "docx" -> extractDocxContent(file.getInputStream());
            case "md", "markdown" -> extractMarkdownContent(file.getInputStream());
            default -> throw new IOException("不支持的文件类型: " + extension);
        };
    }

    public String extractContent(File file) throws IOException {
        String fileName = file.getName();
        String extension = getFileExtension(fileName).toLowerCase();
        validateFileExtension(extension);

        return switch (extension) {
            case "pdf" -> extractPdfContent(new FileInputStream(file));
            case "doc" -> extractDocContent(new FileInputStream(file));
            case "docx" -> extractDocxContent(new FileInputStream(file));
            case "md", "markdown" -> extractMarkdownContent(new FileInputStream(file));
            default -> throw new IOException("不支持的文件类型: " + extension);
        };
    }

    private String extractPdfContent(InputStream inputStream) throws IOException {
        try (PDDocument document = PDDocument.load(inputStream)) {
            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setSortByPosition(true);
            try {
                String text = stripper.getText(document);
                log.info("Extracted PDF content with sorting, length: {}", text.length());
                return text;
            } catch (Exception e) {
                log.warn("PDF text extraction with position sorting failed, trying without sorting: {}", e.getMessage());
                // Fallback: try without sort
                try {
                    stripper.setSortByPosition(false);
                    String text = stripper.getText(document);
                    log.info("Extracted PDF content (fallback, no sort), length: {}", text.length());
                    return text;
                } catch (Exception e2) {
                    log.warn("PDF text extraction without sorting also failed: {}", e2.getMessage());
                    // Last resort: try loading document differently
                    PDDocument doc2 = PDDocument.load(inputStream);
                    PDFTextStripper stripper2 = new PDFTextStripper();
                    stripper2.setSortByPosition(false);
                    String text = stripper2.getText(doc2);
                    doc2.close();
                    log.info("Extracted PDF content (last resort), length: {}", text.length());
                    return text;
                }
            }
        } catch (IOException e) {
            log.error("Failed to load PDF document: {}", e.getMessage());
            throw new IOException("PDF解析失败: " + e.getMessage());
        }
    }

    private String extractDocContent(InputStream inputStream) throws IOException {
        try (HWPFDocument document = new HWPFDocument(inputStream);
             WordExtractor extractor = new WordExtractor(document)) {
            String text = extractor.getText();
            log.info("Extracted DOC content, length: {}", text.length());
            return text;
        } catch (IOException e) {
            log.error("Failed to extract DOC content", e);
            throw new IOException("Word文档解析失败: " + e.getMessage());
        }
    }

    private String extractDocxContent(InputStream inputStream) throws IOException {
        try (XWPFDocument document = new XWPFDocument(inputStream)) {
            StringBuilder sb = new StringBuilder();
            for (XWPFParagraph paragraph : document.getParagraphs()) {
                String text = paragraph.getText();
                if (StrUtil.isNotBlank(text)) {
                    sb.append(text).append("\n");
                }
            }
            String text = sb.toString();
            log.info("Extracted DOCX content, length: {}", text.length());
            return text;
        } catch (IOException e) {
            log.error("Failed to extract DOCX content", e);
            throw new IOException("Word文档解析失败: " + e.getMessage());
        }
    }

    private String extractMarkdownContent(InputStream inputStream) throws IOException {
        String content = IoUtil.read(inputStream, StandardCharsets.UTF_8);
        Parser parser = Parser.builder().build();
        TextContentRenderer renderer = TextContentRenderer.builder().build();
        String text = renderer.render(parser.parse(content));
        log.info("Extracted Markdown content, length: {}", text.length());
        return text;
    }

    private String getFileExtension(String fileName) {
        if (StrUtil.isBlank(fileName)) {
            return "";
        }
        int lastDotIndex = fileName.lastIndexOf('.');
        if (lastDotIndex == -1 || lastDotIndex == fileName.length() - 1) {
            return "";
        }
        return fileName.substring(lastDotIndex + 1);
    }

    private void validateFileExtension(String extension) throws IOException {
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new IOException("不支持的文件类型: " + extension + ", 支持的类型: " + ALLOWED_EXTENSIONS);
        }
    }

    public List<String> getAllowedExtensions() {
        return ALLOWED_EXTENSIONS;
    }
}