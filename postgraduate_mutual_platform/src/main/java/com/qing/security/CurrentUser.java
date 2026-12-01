package com.qing.security;

import com.qing.entity.TokenEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import javax.servlet.http.HttpServletRequest;
import java.util.Collection;
import java.util.Collections;

public final class CurrentUser {

    public static final String USER_ID = "userId";
    public static final String ROLE = "role";
    public static final String SESSION_TABLE = "sessionTable";

    private CurrentUser() {
    }

    public static Long id(HttpServletRequest request) {
        Object value = request.getAttribute(USER_ID);
        if (value == null) {
            throw new ApiException(401, "请先登录");
        }
        return (Long) value;
    }

    public static String role(HttpServletRequest request) {
        Object value = request.getAttribute(ROLE);
        if (value == null) {
            throw new ApiException(401, "请先登录");
        }
        return value.toString();
    }

    public static boolean isAdmin(HttpServletRequest request) {
        return "admin".equals(role(request));
    }

    public static Authentication authentication(TokenEntity token) {
        Collection<GrantedAuthority> authorities = Collections.singletonList(
                new SimpleGrantedAuthority("ROLE_" + token.getRole().toUpperCase()));
        return new UsernamePasswordAuthenticationToken(token.getUserId(), null, authorities);
    }
}
