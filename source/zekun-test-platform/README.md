# Zekun Test Platform

> 一个可独立运行、零外部依赖的**测试管理平台**：覆盖「特性 → 用例 → 执行 → 缺陷 → 报告 → 看板」全链路。
> Java 21 · Spring Boot 3.5 · H2 · 单页前端 · 一键启动。

<p align="center">
  <img src="docs/ui/dashboard.png" alt="质量看板" width="880"/>
</p>

| 测试设计 | 测试执行 |
|---|---|
| ![测试设计](docs/ui/design.png) | ![测试执行](docs/ui/execute.png) |
| **缺陷管理** | **测试报告** |
| ![缺陷管理](docs/ui/defect.png) | ![测试报告](docs/ui/report.png) |
| **接口与时序** | |
| ![接口与时序](docs/ui/api.png) | |

---

## 一、这个工程是做什么的

Zekun Test Platform 解决的是测试团队最典型的三个问题：

| 问题 | 平台给出的答案 |
|------|----------------|
| **用例散落在 Excel / 文档里，没有归属** | 特性树（FD 一级目录 → FC 功能点）承载用例，每条用例必须挂在 FC 下，并带步骤与预期结果 |
| **「测了没有、测到哪一步」说不清** | 执行计划把用例组织成可指派的工作项，逐条记录结论（通过/失败/阻塞/不适用）与执行人、执行时间 |
| **失败用例与缺陷脱节，发布前拿不出结论** | 执行失败**自动提单**并回写缺陷号；缺陷走**显式状态机**闭环；报告按规则自动给出发布结论并留快照 |

核心业务规则（都在代码里有对应实现，不是文档口号）：

1. 用例只能归属 **FC**（二级特性），且至少有 1 个测试步骤。
2. 只有 **已评审（APPROVED）** 的用例才能导入执行计划。
3. 同一用例重复导入计划 → 自动去重（幂等）。
4. 执行结论为 **失败** 时自动生成缺陷；若该计划用例已有**活跃缺陷**则复用，不重复开单。
5. 提单与结果回写处于**同一事务**，不会出现「失败但没缺陷」的孤儿数据。
6. 缺陷状态流转必须命中状态机表，非法跳转返回 400 并提示当前允许的状态。
7. 报告结论是**发布闸门**：活跃 Blocker 或全量阻塞 → `FAIL`；有失败/活跃缺陷 → `CONDITIONAL_PASS`；否则 `PASS`。
8. 计划关闭后不再接受导入与结果提交。

---

## 二、展示效果

打开 `http://localhost:8080/` 即是工作台，左侧 5 个业务视图 + 1 个接口视图：

### 1. 质量看板
- 4 个 KPI：特性覆盖率、执行通过率、活跃缺陷、进行中计划
- 特性覆盖与通过率条形对比（按二级特性汇总）
- 缺陷状态分布 / 执行结论分布
- 最近 10 条执行流水（含关联缺陷号）

### 2. 测试设计
- 左侧特性树（FD/FC，节点带用例计数），右侧用例表格
- 用例详情（步骤 / 预期）、新增、编辑、删除、评审通过
- 已评审用例再次编辑会自动退回草稿，强制重新评审

### 3. 测试执行
- 计划卡片：通过率进度条、通过/失败/阻塞/未执行计数
- 「从设计导入用例」弹层：只允许勾选已评审用例，支持统一指派
- 用例表格：行内下拉指派执行人、四个结论按钮一键提交；失败弹层填写现象并自动提单
- 计划关闭、生成报告

### 4. 缺陷管理
- 按状态筛选（Open / Accepted / Fixed / Regression Test / Reopen / Rejected / Deferred / Closed）
- 严重级别徽标、处理人、关联用例
- **下拉框只列出状态机允许的目标状态**，非法流转在服务端也会被拒绝
- 缺陷详情含完整处理历史时间线

### 5. 测试报告
- 结论徽标（通过 / 有条件通过 / 不通过）+ 5 项 KPI
- 失败/阻塞用例（发布风险项）与关联缺陷清单
- 报告是**生成时快照**，后续数据变化不影响历史报告

### 6. 接口与时序
- 25 个 REST 接口清单（方法 / 路径 / 说明）
- 6 张可切换的调用时序图 + Mermaid 源码

> 界面为自研单页（无 CDN、无构建步骤），断网也能用；`assets` 全部内联。

---

## 三、运用场景

| 场景 | 使用方式 |
|------|----------|
| **迭代回归测试** | 每个版本建一个执行计划，从设计库导入该版本相关用例，按执行人分派，每天看板跟踪进度 |
| **发布评审会** | 一键生成报告，结论 + 风险项 + 缺陷清单直接作为发布准入依据，快照可归档 |
| **测试资产沉淀** | 特性树按产品模块划分，用例随需求迭代持续维护，避免重复编写 |
| **缺陷闭环跟踪** | 测试提单 → 开发受理 → 修复 → 回归 → 关闭，每一步都有历史记录，可追溯「谁在什么时候改了什么」 |
| **自动化平台的后端底座** | REST 接口语义清晰、返回统一，可被 CI/Jenkins、自动化脚本或其他前端直接调用（例如执行结果由自动化任务回填） |
| **面试 / 作品集演示** | `java -jar` 一条命令启动，内置「账号中心 V2.3」完整演示数据，5 分钟可讲完整条链路 |

---

## 四、快速开始

### 环境
- JDK 21
- Maven 3.6+（可选，直接用已构建 jar 则不需要）

### 方式一：直接运行 jar

```bash
java -jar target/zekun-test-platform.jar
# 浏览器打开 http://localhost:8080/
```

### 方式二：从源码构建

```bash
cd zekun-test-platform
mvn -s tools/maven-settings.xml clean package -DskipTests
java -jar target/zekun-test-platform.jar
```

> 仓库根目录的 `pom.xml` 是一个指向本模块的聚合 POM，在 `source/` 下执行 `mvn package` 等价。

### 常用地址
| 地址 | 说明 |
|------|------|
| `http://localhost:8080/` | 工作台 |
| `http://localhost:8080/?view=design` | 直达视图（可选 `dashboard` / `design` / `execute` / `defect` / `report` / `api`） |
| `http://localhost:8080/api/dashboard` | 看板数据 |
| `http://localhost:8080/h2-console` | H2 控制台（JDBC URL `jdbc:h2:mem:zekun`，用户名密码均为 `zekun`） |

### 数据持久化
默认使用内存库，重启即恢复演示数据。需要持久化时修改 `application.yml`：

```yaml
spring:
  datasource:
    url: jdbc:h2:file:./data/zekun;MODE=MySQL;DATABASE_TO_LOWER=TRUE
  sql:
    init:
      mode: always   # 首次建表，后续可改为 never
```

---

## 五、技术架构

```
source/
└── zekun-test-platform/
    ├── pom.xml
    ├── tools/maven-settings.xml        # 仅公共 Maven Central，构建可复现
    ├── docs/
    │   ├── sequence/                   # 6 张时序图（.mmd）+ 总览 README
    │   └── screenshot-dashboard.png
    └── src/main/
        ├── java/com/zekun/testplatform/
        │   ├── common/                 # ApiResponse / BizException / 全局异常 / 枚举 / 用户上下文
        │   ├── design/                 # 特性树 + 用例 + 步骤（DesignController）
        │   ├── execute/                # 计划 + 导入 + 指派 + 结果（ExecuteController）
        │   ├── defect/                 # 缺陷 + 状态机（DefectController）
        │   ├── report/                 # 报告生成与快照（ReportController）
        │   └── dashboard/              # 看板聚合（DashboardController）
        └── resources/
            ├── application.yml
            ├── db/schema.sql           # 8 张表
            ├── db/data.sql             # 演示数据
            └── static/index.html       # 单页工作台
```

- **分层**：Controller → Service → `JdbcTemplate`（参数化 SQL，无 ORM 魔法）
- **模型**：Java 21 `record` 承载请求/视图对象，语义即文档
- **事务**：跨表写操作统一 `@Transactional`（用例+步骤、提单+历史、结果+缺陷号回写）
- **异常**：业务异常 `BizException`（带 HTTP 状态）→ `GlobalExceptionHandler` 统一转 `ApiResponse`
- **统计口径**：通过率 = 通过 /（通过 + 失败 + 阻塞），未执行不计入分母
- **依赖指向**：单向，唯一的跨域联动是「执行域 → 缺陷域」

### 数据模型（8 张表）

```mermaid
erDiagram
    zk_feature ||--o{ zk_feature : "parent"
    zk_feature ||--o{ zk_test_case : "as FC"
    zk_test_case ||--o{ zk_case_step : "steps"
    zk_test_plan ||--o{ zk_plan_case : "contains"
    zk_test_case ||--o{ zk_plan_case : "executed as"
    zk_plan_case ||--o{ zk_defect : "fails into"
    zk_defect ||--o{ zk_defect_history : "history"
    zk_test_plan ||--o{ zk_test_report : "snapshot"

    zk_feature { string id PK  string parent_id  string type "FD/FC"  string name }
    zk_test_case { string id PK  string feature_id FK  string priority  string status "DRAFT/APPROVED" }
    zk_case_step { bigint id PK  string case_id FK  int step_no  string action  string expected }
    zk_test_plan { string id PK  string name  string status "RUNNING/CLOSED" }
    zk_plan_case { string id PK  string plan_id FK  string case_id FK  string owner  string result  string defect_no }
    zk_defect { string id PK  string no UK  string severity  string state  string plan_case_id }
    zk_defect_history { bigint id PK  string defect_id FK  string from_state  string to_state }
    zk_test_report { string id PK  string plan_id FK  string verdict  double pass_rate }
```

---

## 六、接口清单

统一返回：`{"code":0,"message":"success","data":...}`，错误时 `code` 为 HTTP 状态码。

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/api/dashboard` | 看板聚合数据 |
| GET | `/api/design/features` | 特性树（含用例统计） |
| POST | `/api/design/features` | 新建 FD / FC |
| DELETE | `/api/design/features/{id}` | 删除特性（有子节点或用例时拒绝） |
| GET | `/api/design/features/{featureId}/cases` | 按特性列出用例 |
| GET | `/api/design/cases/{id}` | 用例详情 |
| POST | `/api/design/cases` | 新增用例 |
| PUT | `/api/design/cases/{id}` | 修改用例（已评审退回草稿） |
| DELETE | `/api/design/cases/{id}` | 删除用例 |
| POST | `/api/design/cases/{id}/approve` | 评审通过 |
| GET | `/api/execute/plans` | 计划列表（实时进度） |
| POST | `/api/execute/plans` | 新建计划 |
| POST | `/api/execute/plans/{planId}/cases` | 导入用例 |
| GET | `/api/execute/plans/{planId}/cases` | 计划明细与汇总 |
| POST | `/api/execute/plans/{planId}/cases/{planCaseId}/assign` | 指派执行人 |
| POST | `/api/execute/plans/{planId}/cases/{planCaseId}/result` | 提交执行结果（失败自动提单） |
| POST | `/api/execute/plans/{planId}/close` | 关闭计划 |
| GET | `/api/defects` | 缺陷列表（可按 `state` / `severity` 过滤） |
| GET | `/api/defects/states` | 状态机元数据 |
| GET | `/api/defects/{id}` | 缺陷详情（含历史） |
| POST | `/api/defects` | 手工提单 |
| POST | `/api/defects/{id}/transit` | 状态流转 |
| POST | `/api/reports/plans/{planId}` | 生成报告 |
| GET | `/api/reports` | 报告列表 |
| GET | `/api/reports/{id}` | 报告详情 |

### 调用示例（curl）

```bash
# 提交失败结论（返回自动生成的缺陷号）
curl -X POST http://localhost:8080/api/execute/plans/plan-v23/cases/pc-002/result \
     -H 'Content-Type: application/json' \
     -d '{"result":"FAIL","remark":"锁定弹窗未弹出"}'

# 缺陷流转（非法目标状态会返回 400 及可选状态）
curl -X POST http://localhost:8080/api/defects/d-001/transit \
     -H 'Content-Type: application/json' \
     -d '{"targetState":"Regression Test","comment":"提交回归"}'

# 生成报告
curl -X POST http://localhost:8080/api/reports/plans/plan-v23
```

---

## 七、调用时序图

完整时序图见 **[docs/sequence/README.md](docs/sequence/README.md)**（含全景图、逐条链路与分层依赖图）。

| 链路 | 文件 |
|------|------|
| ① 用例设计与评审 | [01-case-design-and-review.mmd](docs/sequence/01-case-design-and-review.mmd) |
| ② 建计划 / 导入用例 / 指派 | [02-plan-and-import.mmd](docs/sequence/02-plan-and-import.mmd) |
| ③ 执行失败 → 自动提单（核心） | [03-execute-fail-auto-defect.mmd](docs/sequence/03-execute-fail-auto-defect.mmd) |
| ④ 缺陷状态机流转 | [04-defect-state-machine.mmd](docs/sequence/04-defect-state-machine.mmd) |
| ⑤ 发布闸门：生成报告 | [05-report-release-gate.mmd](docs/sequence/05-report-release-gate.mmd) |
| ⑥ 看板聚合查询 | [06-dashboard-aggregation.mmd](docs/sequence/06-dashboard-aggregation.mmd) |

---

## 八、设计取舍

| 决策 | 理由 |
|------|------|
| 单体而非微服务 | 作品需要「一条命令跑起来」；原工程的 Eureka + Config + Feign 拆分带来的是 13 个进程的启动成本和空白页，而不是业务价值 |
| H2 而非外部数据库 | 零配置、可内存可文件；SQL 使用标准写法，切 MySQL 只需改驱动与 URL |
| `JdbcTemplate` 而非 ORM | 8 张表、几十条 SQL，显式 SQL 更易读也更易讲清数据流；避免 ORM 的隐式行为 |
| 前端自研单页 | 无构建、无 CDN、断网可用；评审者双击 `index.html` 就能看到接口与时序 |
| 状态机用常量表 | 可读、可测、可审计；新增状态只改一处，前端自动跟随 |
| 报告落快照 | 发布结论必须可追溯，不能被后续数据篡改 |

---

## 九、已验证内容

启动后执行 25 项端到端校验全部通过，覆盖：

- 特性 FD/FC 创建；用例挂 FD 被拒；无用例步骤被拒
- 未评审用例导入计划被拒；重复导入被拒；正常导入 2 条
- 执行通过；执行失败自动提单并返回缺陷号；重复失败复用同一活跃缺陷；非法结论被拒
- 非法状态流转被拒；`Accepted → Fixed → Regression Test → Closed` 全链路可走通；历史记录条数正确
- 生成报告且结论为 `CONDITIONAL_PASS`
- 关闭计划后提交结果被拒；有用例的特性删除被拒；首页可访问

---

## 十、License

仅用于个人作品展示。演示数据（账号中心等）均为虚构。
