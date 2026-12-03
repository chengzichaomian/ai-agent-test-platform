# Zekun Test Platform · 调用时序图总览

本目录保存平台**全部 6 条核心链路**的调用时序图（Mermaid 源文件），与代码一一对应。

- 每个 `.mmd` 文件可直接在 Typora / VS Code（Markdown Preview Mermaid Support）/ GitHub / GitLab / mermaid.live 中渲染。
- 工作台内「接口与时序」页内置同一份源码，可直接查看。

---

## 0. 全景时序（从用例设计到发布闸门）

```mermaid
sequenceDiagram
    autonumber
    actor E as 测试工程师
    actor M as 测试经理 / 发布负责人
    participant UI as Workbench 前端（单页）
    participant API as REST 层（5 个 Controller）
    participant DS as Design 域
    participant EX as Execute 域
    participant DF as Defect 域
    participant RP as Report 域
    participant DB as H2 / JdbcTemplate

    rect rgb(238, 243, 255)
    Note over E,DB: 阶段一 · 测试设计
    E->>UI: 维护特性树、编写用例与步骤
    UI->>API: POST /api/design/cases
    API->>DS: TestCaseService.create（校验归属 FC、步骤非空）
    DS->>DB: insert zk_test_case + zk_case_step
    E->>UI: 评审通过
    UI->>API: POST /api/design/cases/{id}/approve
    API->>DS: approve → status=APPROVED
    end

    rect rgb(238, 249, 243)
    Note over E,DB: 阶段二 · 测试执行
    E->>UI: 新建计划并导入已评审用例
    UI->>API: POST /api/execute/plans/{planId}/cases
    API->>EX: TestPlanService.importCases（去重 + 评审校验）
    EX->>DB: insert zk_plan_case
    E->>UI: 逐条提交执行结论
    UI->>API: POST .../cases/{planCaseId}/result
    API->>EX: CaseExecuteService.submit
    EX->>DF: raiseIfAbsent（仅 FAIL 触发）
    DF->>DB: insert zk_defect + zk_defect_history
    EX->>DB: update zk_plan_case（result / defect_no）
    end

    rect rgb(253, 243, 230)
    Note over E,DB: 阶段三 · 缺陷闭环
    E->>UI: 流转缺陷状态
    UI->>API: POST /api/defects/{id}/transit
    API->>DF: DefectService.transit
    DF->>DF: DefectStateMachine.canTransit 校验
    DF->>DB: update zk_defect + insert zk_defect_history
    end

    rect rgb(245, 240, 255)
    Note over M,DB: 阶段四 · 发布闸门
    M->>UI: 生成测试报告
    UI->>API: POST /api/reports/plans/{planId}
    API->>RP: ReportService.generate（判定 PASS / 有条件通过 / FAIL）
    RP->>DB: insert zk_test_report（快照）
    M->>UI: 打开质量看板
    UI->>API: GET /api/dashboard
    API->>DB: 多处 SQL 聚合
    end
```

---

## 1. 逐条链路索引

| 编号 | 文件 | 场景 | 关键类 |
|------|------|------|--------|
| ① | [01-case-design-and-review.mmd](./01-case-design-and-review.mmd) | 用例设计与评审 | `DesignController` → `TestCaseService` / `FeatureService` |
| ② | [02-plan-and-import.mmd](./02-plan-and-import.mmd) | 建计划、导入用例、指派执行人 | `ExecuteController` → `TestPlanService` |
| ③ | [03-execute-fail-auto-defect.mmd](./03-execute-fail-auto-defect.mmd) | 执行失败 → 自动提单（**核心链路**） | `CaseExecuteService` → `DefectService` |
| ④ | [04-defect-state-machine.mmd](./04-defect-state-machine.mmd) | 缺陷状态机流转 | `DefectService` → `DefectStateMachine` |
| ⑤ | [05-report-release-gate.mmd](./05-report-release-gate.mmd) | 发布闸门：生成测试报告 | `ReportController` → `ReportService` |
| ⑥ | [06-dashboard-aggregation.mmd](./06-dashboard-aggregation.mmd) | 看板聚合查询 | `DashboardController` → `DashboardService` |

---

## 2. 分层与依赖方向

```mermaid
flowchart LR
    subgraph L1["接入层（web）"]
        UI["Workbench 单页 index.html"]
    end
    subgraph L2["控制器层"]
        DC["DesignController"]
        EC["ExecuteController"]
        DFC["DefectController"]
        RC["ReportController"]
        DAC["DashboardController"]
    end
    subgraph L3["领域服务层"]
        FS["FeatureService"]
        CS["TestCaseService"]
        PS["TestPlanService"]
        ES["CaseExecuteService"]
        DS["DefectService"]
        SM["DefectStateMachine"]
        RS["ReportService"]
        DAS["DashboardService"]
    end
    subgraph L4["数据访问"]
        JDBC["JdbcTemplate"]
        DB[("H2 / MySQL")]
    end

    UI -->|HTTP JSON| L2
    DC --> FS
    DC --> CS
    EC --> PS
    EC --> ES
    DFC --> DS
    RC --> RS
    DAC --> DAS
    ES --> PS
    ES --> DS
    DS --> SM
    FS --> JDBC
    CS --> JDBC
    PS --> JDBC
    ES --> JDBC
    DS --> JDBC
    RS --> JDBC
    DAS --> JDBC
    JDBC --> DB
```

> 依赖方向单向：**控制器 → 领域服务 → JdbcTemplate**。
> 唯一的跨域调用是「执行域 → 缺陷域」（失败自动提单）与「执行域 → 计划域」（计划状态校验），
> 均通过 Spring 构造器注入完成，无循环依赖。
