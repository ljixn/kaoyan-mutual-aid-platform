package com.qing.security;

import com.qing.common.R;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableGlobalMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configuration.WebSecurityConfigurerAdapter;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.boot.actuate.autoconfigure.security.servlet.EndpointRequest;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;

@Configuration
@EnableWebSecurity
@EnableGlobalMethodSecurity(prePostEnabled = true)
public class SecurityConfig extends WebSecurityConfigurerAdapter {

    private final TokenAuthenticationFilter tokenAuthenticationFilter;
    private final JsonResponseWriter responseWriter;
    private final List<String> allowedOrigins;

    public SecurityConfig(TokenAuthenticationFilter tokenAuthenticationFilter,
                          JsonResponseWriter responseWriter,
                          @Value("${app.cors.allowed-origins:http://localhost:8081,http://127.0.0.1:8081}") List<String> allowedOrigins) {
        this.tokenAuthenticationFilter = tokenAuthenticationFilter;
        this.responseWriter = responseWriter;
        this.allowedOrigins = allowedOrigins;
    }

    @Override
    protected void configure(HttpSecurity http) throws Exception {
        http.cors().and().csrf().disable()
                .sessionManagement().sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                .and().exceptionHandling()
                .authenticationEntryPoint((request, response, exception) ->
                        responseWriter.write(response, 401, R.error(401, "请先登录")))
                .accessDeniedHandler((request, response, exception) ->
                        responseWriter.write(response, 403, R.error(403, "无权执行该操作")))
                .and().authorizeRequests()
                .antMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                .requestMatchers(EndpointRequest.to("health")).permitAll()
                .antMatchers("/", "/login.html", "/index/**", "/front/**", "/backend/**", "/static/**",
                        "/css/**", "/js/**", "/img/**", "/fonts/**", "/favicon.ico", "/error",
                        "/actuator/health", "/actuator/health/**").permitAll()
                .antMatchers("/admin/login", "/student/login", "/teacher/login",
                        "/student/register", "/teacher/register").permitAll()
                .antMatchers("/student/autoLogin", "/teacher/autoLogin", "/student/logout", "/teacher/logout", "/admin/logout").permitAll()
                .antMatchers("/admin/register", "/admin/resetPass").hasRole("ADMIN")
                .antMatchers("/admin/**", "/config/**", "/category/**", "/materialcategory/**",
                        "/informationcategory/**", "/commoditycategory/**").hasRole("ADMIN")
                .antMatchers(HttpMethod.GET, "/commodity/list", "/commodity/detail/**", "/commodity/info/**",
                        "/experience/hotArticleList", "/experience/latestArticleList", "/experience/detail/**",
                        "/experience/list",
                        "/information/list", "/information/detail/**", "/information/latestArticleList",
                        "/information/hotArticleList", "/material/list", "/material/detail/**", "/material/info/**",
                        "/forum/flist", "/forum/searchList", "/forum/list/**", "/discusscommodity/list",
                        "/discussexperience/list", "/discussinformation/list", "/discussmaterial/list",
                        "/userRating/summary", "/option/**").permitAll()
                .antMatchers("/file/download").permitAll()
                .antMatchers("/recommendation/getConfig", "/recommendation/statistics",
                        "/recommendation/metrics", "/recommendation/regenerateAll").hasRole("ADMIN")
                .antMatchers("/student/page", "/student/save", "/student/delete",
                        "/teacher/page", "/teacher/save", "/teacher/delete").hasRole("ADMIN")
                .antMatchers("/information/page", "/information/save", "/information/update", "/information/delete",
                        "/information/info/**").hasRole("ADMIN")
                .antMatchers("/student/**", "/teacher/**").authenticated()
                .anyRequest().hasAnyRole("ADMIN", "STUDENT", "TEACHER")
                .and().addFilterBefore(tokenAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);
        http.headers().contentTypeOptions().and().frameOptions().sameOrigin();
        http.requestCache().disable();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(allowedOrigins);
        configuration.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(Arrays.asList("Token", "Authorization", "Content-Type", "Accept"));
        configuration.setExposedHeaders(Arrays.asList("Content-Disposition"));
        configuration.setAllowCredentials(true);
        configuration.setMaxAge(3600L);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
