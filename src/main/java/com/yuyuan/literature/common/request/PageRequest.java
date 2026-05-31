package com.yuyuan.literature.common.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Data;

@Data
@Schema(description = "分页请求")
public class PageRequest extends BaseRequest {

    @Schema(description = "当前页码", example = "1")
    @Min(value = 1, message = "页码最小为1")
    private Long current = 1L;

    @Schema(description = "每页大小", example = "10")
    @Min(value = 1, message = "每页大小最小为1")
    @Max(value = 100, message = "每页大小最大为100")
    private Long pageSize = 10L;
}