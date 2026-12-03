-- =============================================================
-- 演示数据：一个「账号中心迭代」的完整生命周期快照
--   FD 账号中心
--    ├─ FC 登录认证      (3 条用例)
--    ├─ FC 账号安全      (2 条用例)
--    └─ FC 个人资料      (2 条用例)
--   执行计划：账号中心 V2.3 回归
--   缺陷：ZK-0001 ~ ZK-0003，覆盖 Open / Fixed / Reopen 三种状态
-- =============================================================

insert into zk_feature (id, parent_id, name, type, owner, description, created_at) values
('fd-account', null, '账号中心', 'FD', 'Zekun', '账号域一级特性目录', '2026-11-01 09:00:00'),
('fc-login',   'fd-account', '登录认证', 'FC', 'Zekun', '手机号/密码、短信验证码、第三方登录', '2026-11-01 09:05:00'),
('fc-security','fd-account', '账号安全', 'FC', 'Zekun', '密码策略、锁定策略、异地登录提醒', '2026-11-01 09:06:00'),
('fc-profile', 'fd-account', '个人资料', 'FC', 'Zekun', '头像、昵称、绑定手机号', '2026-11-01 09:07:00');

insert into zk_test_case (id, feature_id, name, priority, status, precondition, created_by, created_at, updated_at) values
('c-001','fc-login','正确手机号+正确密码登录','P0','APPROVED','账号已注册且未被锁定','Zekun','2026-11-02 10:00:00','2026-11-02 10:30:00'),
('c-002','fc-login','密码错误 5 次后账号锁定','P1','APPROVED','账号已注册','Zekun','2026-11-02 10:05:00','2026-11-02 10:30:00'),
('c-003','fc-login','短信验证码 60 秒内可重复使用','P2','APPROVED','已获取有效验证码','Zekun','2026-11-02 10:10:00','2026-11-02 10:30:00'),
('c-004','fc-security','修改密码后旧密码立即失效','P1','APPROVED','账号已登录','Zekun','2026-11-02 11:00:00','2026-11-02 11:20:00'),
('c-005','fc-security','异地登录触发风险提醒','P2','APPROVED','账号已开启风险提醒','Zekun','2026-11-02 11:05:00','2026-11-02 11:20:00'),
('c-006','fc-profile','上传头像后 1 秒内完成压缩','P2','APPROVED','已登录','Zekun','2026-11-02 14:00:00','2026-11-02 14:10:00'),
('c-007','fc-profile','绑定新手机号需二次验证','P1','APPROVED','已登录且原手机号可用','Zekun','2026-11-02 14:05:00','2026-11-02 14:10:00');

insert into zk_case_step (case_id, step_no, action, expected) values
('c-001',1,'打开登录页，输入已注册手机号 13800000001 与正确密码','进入首页，登录态写入 Cookie'),
('c-001',2,'刷新页面','仍保持登录态'),
('c-002',1,'连续 5 次输入错误密码','第 5 次返回“账号锁定 30 分钟”'),
('c-002',2,'用正确密码再次登录','提示账号已锁定，拒绝登录'),
('c-003',1,'获取验证码并重复提交同一验证码','两次均校验通过，验证码不失效'),
('c-004',1,'在设置页修改密码为 NewPass@2026','修改成功，强制重新登录'),
('c-004',2,'使用旧密码登录','登录失败，提示密码错误'),
('c-005',1,'从异地 IP 登录','收到风险提醒短信与站内消息'),
('c-006',1,'上传 5MB JPEG 头像','1 秒内上传完成并返回压缩后的 URL'),
('c-007',1,'在个人资料中绑定新手机号 13900000002','要求输入原手机号验证码'),
('c-007',2,'输入错误验证码','绑定失败，手机号保持不变');

insert into zk_test_plan (id, name, owner, start_date, end_date, status, created_by, created_at) values
('plan-v23','账号中心 V2.3 回归','Zekun','2026-11-20','2026-11-28','RUNNING','Zekun','2026-11-19 18:00:00');

insert into zk_plan_case (id, plan_id, case_id, owner, result, remark, executed_by, executed_at, defect_no) values
('pc-001','plan-v23','c-001','Zekun','PASS',null,'Zekun','2026-11-20 10:12:00',null),
('pc-002','plan-v23','c-002','Zekun','FAIL','第 4 次错误即锁定，与预期的第 5 次不一致，且锁定弹窗文案缺失','Zekun','2026-11-20 10:20:00','ZK-0001'),
('pc-003','plan-v23','c-003','Zekun','FAIL','验证码 30 秒后即失效，与需求 60 秒不符','Zekun','2026-11-20 10:31:00','ZK-0002'),
('pc-004','plan-v23','c-004','Zekun','PASS',null,'Zekun','2026-11-20 14:02:00',null),
('pc-005','plan-v23','c-005','Zekun','BLOCK','测试环境短信网关不可用，阻塞','Zekun','2026-11-20 14:20:00',null),
('pc-006','plan-v23','c-006','Zekun','PASS',null,'Zekun','2026-11-21 09:40:00',null),
('pc-007','plan-v23','c-007','Zekun','NOT_EXECUTED',null,'Zekun',null,null);

insert into zk_defect (id, no, title, severity, state, case_id, plan_id, plan_case_id, assignee, description, created_by, created_at, updated_at) values
('d-001','ZK-0001','[执行失败] 密码错误 5 次后账号锁定','Major','Fixed','c-002','plan-v23','pc-002','Zekun','第 4 次错误即锁定，锁定弹窗文案缺失','Zekun','2026-11-20 10:20:00','2026-11-22 11:00:00'),
('d-002','ZK-0002','[执行失败] 短信验证码 60 秒内可重复使用','Blocker','Reopen','c-003','plan-v23','pc-003','Zekun','验证码 30 秒后即失效，与需求 60 秒不符；修复后回归仍复现','Zekun','2026-11-20 10:31:00','2026-11-23 16:40:00'),
('d-003','ZK-0003','登录页在窄屏下按钮被遮挡','Minor','Open','c-001','plan-v23',null,'Zekun','iPhone SE 尺寸下“忘记密码”链接被裁切','Zekun','2026-11-21 15:00:00','2026-11-21 15:00:00');

insert into zk_defect_history (defect_id, from_state, to_state, operator, comment, created_at) values
('d-001',null,'Open','Zekun','用例执行失败自动提单','2026-11-20 10:20:00'),
('d-001','Open','Accepted','Zekun','开发确认可复现','2026-11-20 16:00:00'),
('d-001','Accepted','Fixed','Zekun','修正计数逻辑与弹窗文案','2026-11-22 11:00:00'),
('d-002',null,'Open','Zekun','用例执行失败自动提单','2026-11-20 10:31:00'),
('d-002','Open','Accepted','Zekun','确认为缓存 TTL 配置错误','2026-11-21 10:00:00'),
('d-002','Accepted','Fixed','Zekun','将 TTL 调整为 60 秒','2026-11-22 09:00:00'),
('d-002','Fixed','Regression Test','Zekun','提交回归','2026-11-23 15:00:00'),
('d-002','Regression Test','Reopen','Zekun','回归仍复现，重新打开','2026-11-23 16:40:00'),
('d-003',null,'Open','Zekun','手工提单','2026-11-21 15:00:00');
