package com.yuyuan.literature.common.utils;

import com.yuyuan.literature.common.result.Result;

public class ResponseUtils {

    private ResponseUtils() {
    }

    public static <T> Result<T> ok() {
        return Result.ok();
    }

    public static <T> Result<T> ok(T data) {
        return Result.ok(data);
    }

    public static <T> Result<T> ok(String message, T data) {
        return Result.ok(message, data);
    }

    public static <T> Result<T> error() {
        return Result.error();
    }

    public static <T> Result<T> error(String message) {
        return Result.error(message);
    }

    public static <T> Result<T> error(int code, String message) {
        return Result.error(code, message);
    }
}