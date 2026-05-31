package com.yuyuan.literature.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("literature")
public class Literature {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String originalName;

    private String filePath;

    private Long fileSize;

    private String fileType;

    private Long contentLength;

    private String tags;

    private String description;

    private String readingGuide;

    private Integer status;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    @TableLogic
    private Integer deleted;
}