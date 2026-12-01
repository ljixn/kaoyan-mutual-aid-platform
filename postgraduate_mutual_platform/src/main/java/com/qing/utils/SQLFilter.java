
package com.qing.utils;


import com.qing.entity.EIException;
import org.apache.commons.lang3.StringUtils;

/**
 * SQL过滤，防止非法注入
 */
public class SQLFilter {

    /**
     * SQL注入过滤
     * @param str  待验证的字符串
     */
    public static String sqlInject(String str){
        if(StringUtils.isBlank(str)){
            return null;
        }
        if (!str.matches("[a-z][a-zA-Z0-9_]{0,63}") && !"asc".equalsIgnoreCase(str) && !"desc".equalsIgnoreCase(str)) {
            throw new EIException("排序字段格式不正确", 400);
        }

        return str;
    }
}
