package com.zekun.testplatform.design.service;

import com.zekun.testplatform.common.BizException;
import com.zekun.testplatform.common.CurrentUser;
import com.zekun.testplatform.common.Ids;
import com.zekun.testplatform.design.model.FeatureNode;
import com.zekun.testplatform.design.model.FeatureRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 特性树服务：维护 FD/FC 两级特性目录，并为每个节点聚合用例统计。
 */
@Service
public class FeatureService {

    private final JdbcTemplate jdbc;

    public FeatureService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** 构建完整特性树；用例计数按 feature_id 一次性 group by 得到，避免 N+1 查询。 */
    public List<FeatureNode> tree() {
        List<Map<String, Object>> rows = jdbc.queryForList(
            "select id, parent_id, name, type, owner, description from zk_feature order by type desc, name");
        Map<String, int[]> counts = new LinkedHashMap<>();
        jdbc.query("select feature_id, status, count(1) cnt from zk_test_case group by feature_id, status",
            rs -> {
                int[] slot = counts.computeIfAbsent(rs.getString("feature_id"), k -> new int[3]);
                int cnt = rs.getInt("cnt");
                slot[0] += cnt;
                if ("APPROVED".equals(rs.getString("status"))) {
                    slot[1] += cnt;
                } else {
                    slot[2] += cnt;
                }
            });

        Map<String, FeatureNode> nodes = new LinkedHashMap<>();
        for (Map<String, Object> row : rows) {
            String id = (String) row.get("id");
            int[] slot = counts.getOrDefault(id, new int[3]);
            nodes.put(id, new FeatureNode(id, (String) row.get("parent_id"), (String) row.get("name"),
                (String) row.get("type"), (String) row.get("owner"), (String) row.get("description"),
                new ArrayList<>(), new FeatureNode.Stats(slot[0], slot[1], slot[2])));
        }
        List<FeatureNode> roots = new ArrayList<>();
        for (FeatureNode node : nodes.values()) {
            if (node.parentId() == null || !nodes.containsKey(node.parentId())) {
                roots.add(node);
            } else {
                nodes.get(node.parentId()).children().add(node);
            }
        }
        return roots;
    }

    /** 新增特性：parentId 为空时创建 FD，否则挂到 FD 下成为 FC。 */
    @Transactional
    public String create(FeatureRequest request) {
        String type = "FC";
        if (request.parentId() != null && !request.parentId().isBlank()) {
            List<String> parents = jdbc.queryForList(
                "select type from zk_feature where id = ?", String.class, request.parentId());
            if (parents.isEmpty()) {
                throw BizException.notFound("父特性");
            }
            if (!"FD".equals(parents.get(0))) {
                throw new BizException("特性树只支持两级：FC 只能挂在 FD 下");
            }
        } else {
            type = "FD";
        }
        String id = Ids.next();
        jdbc.update("insert into zk_feature (id, parent_id, name, type, owner, description, created_at) "
                + "values (?, ?, ?, ?, ?, ?, ?)",
            id, request.parentId(), request.name().trim(), type,
            request.owner() == null || request.owner().isBlank() ? CurrentUser.name() : request.owner(),
            request.description(), CurrentUser.now());
        return id;
    }

    /** 删除特性：存在子特性或已挂用例时拒绝，保证目录与用例的一致性。 */
    @Transactional
    public void delete(String id) {
        Integer children = jdbc.queryForObject(
            "select count(1) from zk_feature where parent_id = ?", Integer.class, id);
        Integer cases = jdbc.queryForObject(
            "select count(1) from zk_test_case where feature_id = ?", Integer.class, id);
        if (children != null && children > 0) {
            throw new BizException("请先删除 FD 下的 FC 特性");
        }
        if (cases != null && cases > 0) {
            throw new BizException("该特性下还有 " + cases + " 条用例，无法删除");
        }
        jdbc.update("delete from zk_feature where id = ?", id);
    }

    public String nameOf(String featureId) {
        List<String> names = jdbc.queryForList("select name from zk_feature where id = ?", String.class, featureId);
        return names.isEmpty() ? null : names.get(0);
    }

    public String typeOf(String featureId) {
        List<String> types = jdbc.queryForList("select type from zk_feature where id = ?", String.class, featureId);
        return types.isEmpty() ? null : types.get(0);
    }

    /** 返回特性自身 + 所有父特性的名称路径，例如 "登录模块 / 短信验证码"。 */
    public List<String> pathOf(String featureId) {
        List<String> path = new ArrayList<>();
        String current = featureId;
        for (int depth = 0; current != null && depth < 5; depth++) {
            List<Map<String, Object>> rows = jdbc.queryForList(
                "select name, parent_id from zk_feature where id = ?", current);
            if (rows.isEmpty()) {
                break;
            }
            path.add(0, (String) rows.get(0).get("name"));
            current = (String) rows.get(0).get("parent_id");
        }
        return path;
    }
}
