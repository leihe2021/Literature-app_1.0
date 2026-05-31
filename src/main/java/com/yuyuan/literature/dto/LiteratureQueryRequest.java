package com.yuyuan.literature.dto;

import lombok.Data;

@Data
public class LiteratureQueryRequest {
    private Long id;
    private String keyword;
    private String tags;
    private String fileType;
    private String status;
    private Integer pageNum = 1;
    private Integer pageSize = 10;
    private Integer offset;
}
