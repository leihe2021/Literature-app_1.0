package com.yuyuan.literature.common.result;

import lombok.Data;

@Data
public class ResultCode {

    public static final int OK = 200;
    public static final int BAD_REQUEST = 400;
    public static final int UNAUTHORIZED = 401;
    public static final int FORBIDDEN = 403;
    public static final int NOT_FOUND = 404;
    public static final int SERVER_ERROR = 500;

    public static final String OK_MSG = "操作成功";
    public static final String BAD_REQUEST_MSG = "请求参数错误";
    public static final String UNAUTHORIZED_MSG = "未授权";
    public static final String FORBIDDEN_MSG = "禁止访问";
    public static final String NOT_FOUND_MSG = "资源未找到";
    public static final String SERVER_ERROR_MSG = "服务器内部错误";
}