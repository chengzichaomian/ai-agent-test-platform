package com.zekun.testplatform.common;

import org.springframework.http.HttpStatus;

/**
 * 业务异常：由 {@link GlobalExceptionHandler} 统一转换为 {@link ApiResponse}。
 */
public class BizException extends RuntimeException {

    private final HttpStatus status;

    public BizException(String message) {
        this(HttpStatus.BAD_REQUEST, message);
    }

    public BizException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public static BizException notFound(String what) {
        return new BizException(HttpStatus.NOT_FOUND, what + " 不存在");
    }
}
