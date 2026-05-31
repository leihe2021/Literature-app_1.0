package com.yuyuan.literature.common.exception;

public class ValidationException extends BaseException {

    public ValidationException(String message) {
        super(400, message);
    }
}