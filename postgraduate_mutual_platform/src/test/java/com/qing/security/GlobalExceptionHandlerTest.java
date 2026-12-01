package com.qing.security;

import com.qing.common.R;
import com.qing.dto.LoginRequest;
import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;

import static org.assertj.core.api.Assertions.assertThat;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void returnsActualForbiddenHttpStatus() {
        ResponseEntity<R> response = handler.handleApiException(new ApiException(403, "无权访问"));
        assertThat(response.getStatusCodeValue()).isEqualTo(403);
        assertThat(response.getBody().get("code")).isEqualTo(403);
    }

    @Test
    void returnsBadRequestForValidationFailure() throws NoSuchMethodException {
        LoginRequest target = new LoginRequest();
        BeanPropertyBindingResult bindingResult = new BeanPropertyBindingResult(target, "loginRequest");
        bindingResult.addError(new FieldError("loginRequest", "account", "不能为空"));
        MethodParameter parameter = new MethodParameter(getClass().getDeclaredMethod("login", LoginRequest.class), 0);

        ResponseEntity<R> response = handler.handleMethodArgumentNotValid(
                new MethodArgumentNotValidException(parameter, bindingResult));

        assertThat(response.getStatusCodeValue()).isEqualTo(400);
        assertThat(response.getBody().get("code")).isEqualTo(400);
    }

    void login(LoginRequest request) {
    }
}
