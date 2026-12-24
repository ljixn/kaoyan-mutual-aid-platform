package com.qing.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.qing.entity.TokenEntity;
import com.qing.service.TokenService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class TokenAuthenticationFilterTest {

    private final TokenService tokenService = mock(TokenService.class);
    private final TokenAuthenticationFilter filter = new TokenAuthenticationFilter(tokenService,
            new JsonResponseWriter(new ObjectMapper()));

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void passesAnonymousRequestToSecurityAuthorization() throws Exception {
        MockFilterChain chain = new MockFilterChain();
        filter.doFilter(new MockHttpServletRequest(), new MockHttpServletResponse(), chain);
        assertThat(chain.getRequest()).isNotNull();
    }

    @Test
    void passesInvalidTokenToAuthorizationAsAnonymous() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Token", "invalid");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        assertThat(chain.getRequest()).isSameAs(request);
        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }

    @Test
    void setsAuthenticatedUserAndRole() throws Exception {
        TokenEntity token = new TokenEntity();
        token.setUserId(7L);
        token.setRole("student");
        token.setTableName("student");
        when(tokenService.getTokenEntity("valid")).thenReturn(token);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer valid");

        filter.doFilter(request, new MockHttpServletResponse(), new MockFilterChain());

        assertThat(CurrentUser.id(request)).isEqualTo(7L);
        assertThat(CurrentUser.role(request)).isEqualTo("student");
        assertThat(SecurityContextHolder.getContext().getAuthentication().getAuthorities())
                .extracting(Object::toString).containsExactly("ROLE_STUDENT");
    }
}
