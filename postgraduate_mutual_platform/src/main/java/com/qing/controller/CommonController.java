package com.qing.controller;

import com.qing.common.IgnoreAuth;
import com.qing.common.R;
import com.qing.service.CommonService;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.*;

/**
 * 工具接口，获取某个表某个字段的所有值
 */
@RestController
public class CommonController {

    @Autowired
    private CommonService commonService;

    private static final Map<String, Set<String>> OPTION_WHITELIST = new HashMap<>();

    static {
        OPTION_WHITELIST.put("category", Collections.singleton("category_name"));
        OPTION_WHITELIST.put("materialcategory", Collections.singleton("category_name"));
        OPTION_WHITELIST.put("informationcategory", Collections.singleton("category_name"));
        OPTION_WHITELIST.put("commoditycategory", Collections.singleton("category_name"));
    }

    /**
     * 获取table表中的column列表(联动接口)
     */
    @IgnoreAuth
    @RequestMapping("/option/{tableName}/{columnName}")
    public R getOption(@PathVariable("tableName") String tableName,
                       @PathVariable("columnName") String columnName,
                       String level,
                       String parent) {
        if (!isSafeOptionQuery(tableName, columnName)) {
            return R.error("非法查询参数");
        }

        Map<String, Object> params = new HashMap<>();
        params.put("table", tableName);
        params.put("column", columnName);

        if (StringUtils.isNotBlank(level)) {
            params.put("level", level);
        }
        if (StringUtils.isNotBlank(parent)) {
            params.put("parent", parent);
        }

        List<String> data = commonService.getOption(params);
        return R.ok().put("data", data);
    }

    private boolean isSafeOptionQuery(String tableName, String columnName) {
        if (StringUtils.isBlank(tableName) || StringUtils.isBlank(columnName)) {
            return false;
        }
        Set<String> safeColumns = OPTION_WHITELIST.get(tableName.toLowerCase(Locale.ROOT));
        return safeColumns != null && safeColumns.contains(columnName.toLowerCase(Locale.ROOT));
    }
}
