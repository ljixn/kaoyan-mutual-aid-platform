package com.qing.security;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RequestQueryTest {

    @Test
    void acceptsExistingForumSortAliasAndRejectsUnknownColumns() {
        Map<String, Object> params = new HashMap<>();
        params.put("sort", "add_time");
        params.put("order", "desc");

        assertThat(RequestQuery.sanitize(params, "title", "createdTime")).containsEntry("sort", "created_time");

        params.put("sort", "password;drop table student");
        assertThatThrownBy(() -> RequestQuery.sanitize(params, "title")).isInstanceOf(ApiException.class);
    }

    @Test
    void rejectsInvalidPaging() {
        Map<String, Object> params = new HashMap<>();
        params.put("limit", "1000");
        assertThatThrownBy(() -> new com.qing.utils.Query<>(params)).isInstanceOf(ApiException.class)
                .extracting(e -> ((ApiException) e).getStatus().value()).isEqualTo(400);
    }

    @Test
    void alwaysAllowsPrimaryKeyIdSortingUsedByAdminListPages() {
        Map<String, Object> params = new HashMap<>();
        params.put("page", "1");
        params.put("limit", "10");
        params.put("sort", "id");
        params.put("order", "desc");

        Map<String, Object> sanitized = RequestQuery.sanitize(params, "title");
        assertThat(sanitized).containsEntry("sort", "id").containsEntry("order", "desc");
    }
}
