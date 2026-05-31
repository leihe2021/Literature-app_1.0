package com.yuyuan.literature.dto;

import lombok.Data;

import java.util.List;

@Data
public class ClassificationResponse {
    private List<String> tags;
    private String description;
    private String category;
}