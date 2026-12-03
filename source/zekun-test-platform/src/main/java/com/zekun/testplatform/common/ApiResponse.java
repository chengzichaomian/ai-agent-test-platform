package com.zekun.testplatform.common;

/**
 * 统一返回体。
 *
 * @param code 0 表示成功，非 0 表示业务错误
 * @param message 提示信息
 * @param data 业务数据
 */
public record ApiResponse<T>(int code, String message, T data) {

    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>(0, "success", data);
    }

    public static <T> ApiResponse<T> ok() {
        return ok(null);
    }

    public static <T> ApiResponse<T> fail(int code, String message) {
        return new ApiResponse<>(code, message, null);
    }
}
