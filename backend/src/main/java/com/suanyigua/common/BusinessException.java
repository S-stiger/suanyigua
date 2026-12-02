package com.suanyigua.common;

/** 业务异常：code 与前端 ApiResponse 约定一致。 */
public class BusinessException extends RuntimeException {

    private final int code;

    public BusinessException(int code, String message) {
        super(message);
        this.code = code;
    }

    public int getCode() {
        return code;
    }
}
