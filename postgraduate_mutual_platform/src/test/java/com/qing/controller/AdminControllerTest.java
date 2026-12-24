package com.qing.controller;

import com.qing.common.R;
import com.qing.entity.AdminEntity;
import com.qing.dto.LoginRequest;
import com.qing.security.CurrentUser;
import com.qing.security.PasswordService;
import com.qing.service.AdminService;
import com.qing.service.TokenService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AdminControllerTest {

    private final AdminService adminService = mock(AdminService.class);
    private final TokenService tokenService = mock(TokenService.class);
    private final PasswordService passwordService = new PasswordService(new BCryptPasswordEncoder());
    private final AdminController controller = new AdminController();
    private final AdminEntity admin = new AdminEntity();

    @BeforeEach
    void setUp() {
        admin.setId(42L);
        admin.setAccount("target-admin");
        admin.setPassword("old-password-hash");
        ReflectionTestUtils.setField(controller, "adminService", adminService);
        ReflectionTestUtils.setField(controller, "tokenService", tokenService);
        ReflectionTestUtils.setField(controller, "passwordService", passwordService);
        when(adminService.selectOne(any())).thenReturn(admin);
    }

    @Test
    void upgradesLegacyPasswordAfterSuccessfulLogin() {
        admin.setPassword("legacy-password");
        LoginRequest request = new LoginRequest();
        request.setAccount("target-admin");
        request.setPassword("legacy-password");
        when(tokenService.generateToken(42L, "target-admin", "admin", "admin")).thenReturn("new-token");
        when(adminService.updateById(admin)).thenReturn(true);

        R result = controller.login(request);

        assertThat(result.get("token")).isEqualTo("new-token");
        assertThat(admin.getPassword()).isNotEqualTo("legacy-password");
        assertThat(passwordService.matches("legacy-password", admin.getPassword())).isTrue();
        assertThat(passwordService.needsUpgrade(admin.getPassword())).isFalse();
        verify(adminService).updateById(admin);
    }

    @Test
    void revokesTheAdminSessionOnLogout() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setAttribute(CurrentUser.USER_ID, 42L);

        controller.logout(request);

        verify(tokenService).revokeToken(42L, "admin");
    }

    @Test
    void returnsOneTimeRandomPasswordAfterSavingItsHash() {
        when(adminService.update(eq(admin), isNull())).thenReturn(true);
        MockHttpServletResponse response = new MockHttpServletResponse();

        R result = controller.resetPass("target-admin", response);

        String temporaryPassword = (String) result.get("temporaryPassword");
        assertThat(temporaryPassword).hasSize(20).isNotEqualTo("123456");
        assertThat(passwordService.matches(temporaryPassword, admin.getPassword())).isTrue();
        assertThat(admin.getPassword()).doesNotContain(temporaryPassword);
        assertThat(response.getHeader("Cache-Control")).isEqualTo("no-store");
        verify(adminService).update(admin, null);
    }

    @Test
    void doesNotReturnTemporaryPasswordWhenUpdateFails() {
        when(adminService.update(eq(admin), isNull())).thenReturn(false);

        R result = controller.resetPass("target-admin", new MockHttpServletResponse());

        assertThat(result).doesNotContainKey("temporaryPassword");
        assertThat(result.get("msg")).isEqualTo("密码重置失败");
    }
}
