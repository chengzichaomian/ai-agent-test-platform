package com.zekun.testplatform.common;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 当前演示用户上下文。真实产品由网关鉴权后写入，演示工程固定为 Zekun。
 */
public final class CurrentUser {

    public static final String DEFAULT_NAME = "Zekun";

    private CurrentUser() {
    }

    public static String name() {
        return DEFAULT_NAME;
    }

    public static String now() {
        return LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }
}
