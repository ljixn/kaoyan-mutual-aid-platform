package com.qing.security;

import com.qing.dao.OwnedResourceDao;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OwnershipServiceTest {

    private final OwnedResourceDao dao = mock(OwnedResourceDao.class);
    private final OwnershipService service = new OwnershipService(dao);

    @Test
    void ownerCanAccessAndOtherUserIsDenied() {
        MockHttpServletRequest request = request(1L, "student");
        when(dao.countOwned("forum", "created_by", "owner_role", 10L, 1L, "student")).thenReturn(1L);
        assertThatCode(() -> service.requireOwned("forum", 10L, request)).doesNotThrowAnyException();

        when(dao.countOwned("forum", "created_by", "owner_role", 10L, 1L, "student")).thenReturn(0L);
        assertThatThrownBy(() -> service.requireOwned("forum", 10L, request)).isInstanceOf(ApiException.class)
                .extracting(e -> ((ApiException) e).getStatus().value()).isEqualTo(403);
    }

    @Test
    void administratorCanAccessWithoutOwnershipQuery() {
        assertThatCode(() -> service.requireOwned("forum", 10L, request(1L, "admin"))).doesNotThrowAnyException();
        verify(dao, never()).countOwned(eq("forum"), eq("created_by"), any(), anyLong(), anyLong(), any());
    }

    @Test
    void ownershipQueryIncludesRole() {
        MockHttpServletRequest teacherRequest = request(1L, "teacher");
        when(dao.countOwned("commodity", "created_by", "owner_role", 10L, 1L, "teacher")).thenReturn(0L);
        assertThatThrownBy(() -> service.requireOwned("commodity", 10L, teacherRequest))
                .isInstanceOf(ApiException.class);
    }

    @Test
    void rejectsInvalidBatchIdentifiers() {
        assertThatThrownBy(() -> service.requireOwned("forum", Arrays.asList(1L, 1L), request(1L, "student")))
                .isInstanceOf(ApiException.class).extracting(e -> ((ApiException) e).getStatus().value()).isEqualTo(400);
        assertThatThrownBy(() -> service.requireOwned("forum", Arrays.asList(1L, null), request(1L, "student")))
                .isInstanceOf(ApiException.class);
    }

    private MockHttpServletRequest request(Long id, String role) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setAttribute(CurrentUser.USER_ID, id);
        request.setAttribute(CurrentUser.ROLE, role);
        return request;
    }
}
