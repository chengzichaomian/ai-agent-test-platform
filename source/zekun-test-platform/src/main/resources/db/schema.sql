-- =============================================================
-- Zekun Test Platform 数据库结构（H2 / MySQL 兼容写法）
-- 7 张表，覆盖 设计 -> 执行 -> 缺陷 -> 报告 主链路
-- =============================================================

drop table if exists zk_test_report;
drop table if exists zk_defect_history;
drop table if exists zk_defect;
drop table if exists zk_plan_case;
drop table if exists zk_test_plan;
drop table if exists zk_case_step;
drop table if exists zk_test_case;
drop table if exists zk_feature;

-- 特性目录：FD（一级）/ FC（二级）
create table zk_feature (
    id          varchar(32)  not null primary key,
    parent_id   varchar(32),
    name        varchar(128) not null,
    type        varchar(8)   not null,
    owner       varchar(64),
    description varchar(512),
    created_at  varchar(19)  not null
);

-- 用例主体
create table zk_test_case (
    id           varchar(32)  not null primary key,
    feature_id   varchar(32)  not null,
    name         varchar(256) not null,
    priority     varchar(4)   not null,
    status       varchar(16)  not null,
    precondition varchar(2048),
    created_by   varchar(64),
    created_at   varchar(19),
    updated_at   varchar(19)
);
create index idx_case_feature on zk_test_case (feature_id);

-- 用例步骤
create table zk_case_step (
    id       bigint auto_increment primary key,
    case_id  varchar(32) not null,
    step_no  int         not null,
    action   varchar(2048) not null,
    expected varchar(2048)
);
create index idx_step_case on zk_case_step (case_id);

-- 执行计划
create table zk_test_plan (
    id         varchar(32)  not null primary key,
    name       varchar(128) not null,
    owner      varchar(64),
    start_date varchar(10)  not null,
    end_date   varchar(10)  not null,
    status     varchar(16)  not null,
    created_by varchar(64),
    created_at varchar(19)
);

-- 计划用例（执行实例）
create table zk_plan_case (
    id          varchar(32)   not null primary key,
    plan_id     varchar(32)   not null,
    case_id     varchar(32)   not null,
    owner       varchar(64),
    result      varchar(16)   not null,
    remark      varchar(2048),
    executed_by varchar(64),
    executed_at varchar(19),
    defect_no   varchar(16)
);
create index idx_plan_case_plan on zk_plan_case (plan_id);

-- 缺陷
create table zk_defect (
    id           varchar(32)  not null primary key,
    no           varchar(16)  not null,
    title        varchar(512) not null,
    severity     varchar(16)  not null,
    state        varchar(32)  not null,
    case_id      varchar(32),
    plan_id      varchar(32),
    plan_case_id varchar(32),
    assignee     varchar(64),
    description  varchar(2048),
    created_by   varchar(64),
    created_at   varchar(19),
    updated_at   varchar(19)
);
create unique index uk_defect_no on zk_defect (no);

-- 缺陷处理历史
create table zk_defect_history (
    id         bigint auto_increment primary key,
    defect_id  varchar(32) not null,
    from_state varchar(32),
    to_state   varchar(32) not null,
    operator   varchar(64),
    comment    varchar(1024),
    created_at varchar(19)
);

-- 测试报告快照
create table zk_test_report (
    id            varchar(32)  not null primary key,
    plan_id       varchar(32)  not null,
    plan_name     varchar(128),
    verdict       varchar(32)  not null,
    case_total    int,
    passed        int,
    failed        int,
    blocked       int,
    not_executed  int,
    pass_rate     double,
    defect_total  int,
    defect_active int,
    generated_by  varchar(64),
    generated_at  varchar(19)
);
