package com.yuyuan.literature.controller;

import com.yuyuan.literature.common.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/test")
@Tag(name = "测试", description = "测试相关接口")
public class TestController {

    @GetMapping("/hello")
    @Operation(summary = "测试接口", description = "返回简单问候信息")
    public Result<String> hello() {
        return Result.ok("Hello, Literature App!");
    }
}