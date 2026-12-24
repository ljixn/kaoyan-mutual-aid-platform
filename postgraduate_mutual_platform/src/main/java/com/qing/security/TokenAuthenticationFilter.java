package com.qing.security;

import com.qing.common.R;
import com.qing.entity.TokenEntity;
import com.qing.service.TokenService;
import org.springframework.http.HttpMethod;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

@Component
public class TokenAuthenticationFilter extends OncePerRequestFilter {

    private static final Set<String> ALLOWED_ROLES = new HashSet<>(Arrays.asList("admin", "student", "teacher"));

    private final TokenService tokenService;
    private final JsonResponseWriter responseWriter;

    public TokenAuthenticationFilter(TokenService tokenService, JsonResponseWriter responseWriter) {
        this.tokenService = tokenService;
        this.responseWriter = responseWriter;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return HttpMethod.OPTIONS.matches(request.getMethod());
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String token = request.getHeader("Token");
        if (token == null || token.trim().isEmpty()) {
            token = request.getHeader("Authorization");
            if (token != null && token.startsWith("Bearer ")) {
                token = token.substring(7);
            }
        }

        if (token == null || token.trim().isEmpty()) {
            chain.doFilter(request, response);
            return;
        }

        TokenEntity tokenEntity = tokenService.getTokenEntity(token.trim());
        if (tokenEntity == null || !ALLOWED_ROLES.contains(tokenEntity.getRole())) {
            SecurityContextHolder.clearContext();
            request.removeAttribute(CurrentUser.USER_ID);
            request.removeAttribute(CurrentUser.ROLE);
            request.removeAttribute(CurrentUser.SESSION_TABLE);
            // 交给后续 Spring Security 授权规则判断：公开接口按匿名放行，受保护接口仍返回 401。
            chain.doFilter(request, response);
            return;
        }

        request.setAttribute(CurrentUser.USER_ID, tokenEntity.getUserId());
        request.setAttribute(CurrentUser.ROLE, tokenEntity.getRole());
        request.setAttribute(CurrentUser.SESSION_TABLE, tokenEntity.getTableName());
        SecurityContextHolder.getContext().setAuthentication(CurrentUser.authentication(tokenEntity));
        chain.doFilter(request, response);
    }
}
