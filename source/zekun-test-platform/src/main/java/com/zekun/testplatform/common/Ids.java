package com.zekun.testplatform.common;

import java.util.UUID;

/**
 * 主键生成：短 UUID（32 位无连字符），便于与自增 ID 区分并支持分库分表。
 */
public final class Ids {

    private Ids() {
    }

    public static String next() {
        return UUID.randomUUID().toString().replace("-", "");
    }
}
