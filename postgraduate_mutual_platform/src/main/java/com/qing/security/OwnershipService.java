package com.qing.security;

import com.qing.dao.OwnedResourceDao;
import org.springframework.stereotype.Service;

import javax.servlet.http.HttpServletRequest;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

@Service
public class OwnershipService {

    private static final Map<String, OwnerRule> OWNER_COLUMNS;
    private final OwnedResourceDao ownedResourceDao;

    static {
        Map<String, OwnerRule> columns = new HashMap<>();
        columns.put("address", new OwnerRule("user_id", "user_role"));
        columns.put("cart", new OwnerRule("user_id", "user_role"));
        columns.put("store", new OwnerRule("created_by", "owner_role"));
        columns.put("chat", new OwnerRule("user_id", null));
        columns.put("forum", new OwnerRule("created_by", "owner_role"));
        columns.put("commodity", new OwnerRule("created_by", "owner_role"));
        columns.put("material", new OwnerRule("created_by", "owner_role"));
        columns.put("experience", new OwnerRule("created_by", "owner_role"));
        columns.put("information", new OwnerRule("created_by", "owner_role"));
        OWNER_COLUMNS = Collections.unmodifiableMap(columns);
    }

    public OwnershipService(OwnedResourceDao ownedResourceDao) {
        this.ownedResourceDao = ownedResourceDao;
    }

    public void requireOwned(String tableName, Long id, HttpServletRequest request) {
        if (id == null || id <= 0) {
            throw new ApiException(400, "资源编号不正确");
        }
        if (CurrentUser.isAdmin(request)) {
            return;
        }
        OwnerRule rule = OWNER_COLUMNS.get(tableName);
        if (rule == null) {
            throw new IllegalArgumentException("Unsupported owned resource");
        }
        if (ownedResourceDao.countOwned(tableName, rule.ownerColumn, rule.roleColumn, id,
                CurrentUser.id(request), CurrentUser.role(request)) != 1) {
            throw new ApiException(403, "无权访问该资源");
        }
    }

    public void requireOwned(String tableName, Collection<Long> ids, HttpServletRequest request) {
        if (ids == null || ids.isEmpty() || ids.size() > 100 || ids.contains(null)) {
            throw new ApiException(400, "请选择 1 至 100 个有效资源");
        }
        Set<Long> distinctIds = new HashSet<>(ids);
        if (distinctIds.size() != ids.size()) {
            throw new ApiException(400, "资源编号不能重复");
        }
        for (Long id : distinctIds) {
            requireOwned(tableName, id, request);
        }
    }

    public void requireAdmin(HttpServletRequest request) {
        if (!CurrentUser.isAdmin(request)) {
            throw new ApiException(403, "仅管理员可执行该操作");
        }
    }

    public void updateOwnedStatus(String tableName, Long id, String status, HttpServletRequest request) {
        if (CurrentUser.isAdmin(request)) {
            return;
        }
        OwnerRule rule = OWNER_COLUMNS.get(tableName);
        if (rule == null || ownedResourceDao.updateOwnedStatus(tableName, rule.ownerColumn, rule.roleColumn, id,
                CurrentUser.id(request), CurrentUser.role(request), status) != 1) {
            throw new ApiException(403, "无权修改该资源");
        }
    }

    private static final class OwnerRule {
        private final String ownerColumn;
        private final String roleColumn;

        private OwnerRule(String ownerColumn, String roleColumn) {
            this.ownerColumn = ownerColumn;
            this.roleColumn = roleColumn;
        }
    }
}
