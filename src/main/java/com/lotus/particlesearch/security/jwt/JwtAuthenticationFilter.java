package com.lotus.particlesearch.security.jwt;

import com.lotus.particlesearch.security.LoginUser;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * JWT 认证过滤器：每个请求解析 token，校验黑名单后填充 SecurityContext
 */
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    public static final String BLACKLIST_PREFIX = "jwt:blacklist:";

    private final JwtProperties jwtProperties;
    private final JwtTokenProvider tokenProvider;
    private final UserDetailsService userDetailsService;
    private final StringRedisTemplate redisTemplate;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String token = resolveToken(request);
        if (StringUtils.hasText(token) && isNotBlacklisted(token)) {
            Claims claims = tokenProvider.parse(token);
            // 仅 access token 可用于认证
            if (claims != null && !tokenProvider.isRefreshToken(claims)
                    && SecurityContextHolder.getContext().getAuthentication() == null) {
                String username = tokenProvider.getUsername(claims);
                UserDetails userDetails = userDetailsService.loadUserByUsername(username);
                if (userDetails instanceof LoginUser loginUser && loginUser.isEnabled()) {
                    UsernamePasswordAuthenticationToken authentication =
                            new UsernamePasswordAuthenticationToken(
                                    loginUser, null, loginUser.getAuthorities());
                    authentication.setDetails(
                            new WebAuthenticationDetailsSource().buildDetails(request));
                    SecurityContextHolder.getContext().setAuthentication(authentication);
                }
            }
        }
        filterChain.doFilter(request, response);
    }

    private String resolveToken(HttpServletRequest request) {
        String bearer = request.getHeader(jwtProperties.getHeader());
        if (StringUtils.hasText(bearer) && bearer.startsWith(jwtProperties.getTokenPrefix())) {
            return bearer.substring(jwtProperties.getTokenPrefix().length());
        }
        return null;
    }

    private boolean isNotBlacklisted(String token) {
        return !Boolean.TRUE.equals(redisTemplate.hasKey(BLACKLIST_PREFIX + token));
    }
}
