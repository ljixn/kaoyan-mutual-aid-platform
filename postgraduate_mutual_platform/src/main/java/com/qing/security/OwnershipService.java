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

    private static final Map<String, String> OWNER_COLUMNS;
    private final OwnedResourceDao ownedResourceDao;

    static {
        Map<String, String> columns = new HashMap<>();
        columns.put("address", "user_id");
        columns.put("cart", "user_id");
        columns.put("store", "created_by");
        columns.put("chat", "user_id");
        columns.put("forum", "created_by");
        columns.put("commodity", "created_by");
        columns.put("material", "created_by");
        columns.put("experience", "created_by");
        columns.put("information", "created_by");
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
        String ownerColumn = OWNER_COLUMNS.get(tableName);
        if (ownerColumn == null) {
            throw new IllegalArgumentException("Unsupported owned resource");
        }
        if (ownedResourceDao.countOwned(tableName, ownerColumn, id, CurrentUser.id(request)) != 1) {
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
        String ownerColumn = OWNER_COLUMNS.get(tableName);
        if (ownerColumn == null || ownedResourceDao.updateOwnedStatus(tableName, ownerColumn, id,
                CurrentUser.id(request), status) != 1) {
            throw new ApiException(403, "无权修改该资源");
        }
    }
}
