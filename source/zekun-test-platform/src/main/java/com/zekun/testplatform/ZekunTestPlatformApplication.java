package com.zekun.testplatform;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Zekun Test Platform 启动类。
 *
 * <p>单体架构：设计 / 执行 / 缺陷 / 报表 / 看板 五个领域服务运行在同一 JVM 内，
 * 前端静态页由同一个进程托管，不依赖服务注册中心、配置中心或外部数据库。</p>
 */
@SpringBootApplication
public class ZekunTestPlatformApplication {

    public static void main(String[] args) {
        SpringApplication.run(ZekunTestPlatformApplication.class, args);
    }
}
