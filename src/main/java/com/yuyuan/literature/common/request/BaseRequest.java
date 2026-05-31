package com.yuyuan.literature.common.request;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

@Data
@Schema(description = "基础请求类")
public class BaseRequest implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;
}