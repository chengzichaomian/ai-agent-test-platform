# 构建说明

`source/` 为聚合 Maven 工程，仅包含一个可运行模块：

```
source/
├── pom.xml                     # 聚合 POM（等价于 source/zekun-test-platform/pom.xml）
└── zekun-test-platform/
    ├── pom.xml                 # Spring Boot 3.5 + Java 21
    └── tools/maven-settings.xml# 仅指向公共 Maven Central，与任何内网制品库无关
```

## 标准构建

```bash
cd source/zekun-test-platform
mvn -s tools/maven-settings.xml clean package -DskipTests
java -jar target/zekun-test-platform.jar
```

## Windows 封装脚本

本机 `mvn.cmd` 不可用（classworlds 配置损坏），因此提供 `run-maven.ps1`：
直接用 `java` 启动 `plexus-classworlds`，行为与 `mvn` 一致。

```powershell
powershell -File build/run-maven.ps1 -ProjectDir source/zekun-test-platform -Goal "clean package -DskipTests"
```

构建日志实时写入 `%TEMP%\zk-build.out` 与 `%TEMP%\zk-build.err`。

## 端到端自检

服务启动后执行（25 项断言，覆盖设计/执行/缺陷/报告全链路与各条失败路径）：

```powershell
powershell -File build/smoke-test.ps1
```
