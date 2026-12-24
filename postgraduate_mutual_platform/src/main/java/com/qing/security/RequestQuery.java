package com.qing.security;

import org.apache.commons.lang3.StringUtils;
import com.qing.utils.MPUtil;

import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public final class RequestQuery {

    private static final Set<String> PAGING_KEYS = new HashSet<>(Arrays.asList("page", "limit", "sort", "order", "t"));

    private RequestQuery() {
    }

    public static Map<String, Object> sanitize(Map<String, Object> source, String... filters) {
        Set<String> allowed = new HashSet<>(Arrays.asList(filters));
        Map<String, Object> result = new HashMap<>();
        for (Map.Entry<String, Object> entry : source.entrySet()) {
            String key = entry.getKey();
            if (PAGING_KEYS.contains(key) || allowed.contains(key)) {
                result.put(key, entry.getValue());
            }
        }
        String sort = (String) result.get("sort");
        if (StringUtils.isNotBlank(sort)) {
            if ("add_time".equals(sort) && allowed.contains("createdTime")) {
                sort = "createdTime";
                result.put("sort", sort);
            }
            if (!"id".equals(sort) && (!allowed.contains(sort) || !sort.matches("[a-z][a-zA-Z0-9_]{0,63}"))) {
                throw new ApiException(400, "排序字段不受支持");
            }
            if (!sort.contains("_")) {
                result.put("sort", MPUtil.camelToUnderline(sort));
            }
        }
        String order = (String) result.get("order");
        if (order != null && !"asc".equalsIgnoreCase(order) && !"desc".equalsIgnoreCase(order)) {
            throw new ApiException(400, "排序方向不受支持");
        }
        return result;
    }
}
