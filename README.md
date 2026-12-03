# Zekun Test Platform

一个可独立运行的测试管理平台，覆盖「特性 → 用例 → 执行 → 缺陷 → 报告 → 看板」全链路。

- 技术栈：Java 21 · Spring Boot 3.5 · H2 · 自研单页前端
- 一键启动：`java -jar source/zekun-test-platform/target/zekun-test-platform.jar` → http://localhost:8080/

## 目录

| 路径 | 说明 |
|------|------|
| [source/zekun-test-platform](source/zekun-test-platform) | 工程源码、演示数据、时序图、截图 |
| [source/zekun-test-platform/README.md](source/zekun-test-platform/README.md) | 功能说明、运行方式、架构、接口清单 |
| [source/zekun-test-platform/docs/sequence/README.md](source/zekun-test-platform/docs/sequence/README.md) | 完整调用时序图 |
| [build](build) | 构建脚本（Maven 启动器封装、端到端自检脚本） |

## 构建

```bash
cd source/zekun-test-platform
mvn -s tools/maven-settings.xml clean package -DskipTests
```

## 本地环境刷新

```powershell
powershell -File build/run-maven.ps1 -ProjectDir source/zekun-test-platform -Goal "clean package -DskipTests"
powershell -File build/smoke-test.ps1     # 服务启动后执行 25 项端到端自检
```
