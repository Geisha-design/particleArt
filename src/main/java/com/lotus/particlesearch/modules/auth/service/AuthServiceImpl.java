package com.lotus.particlesearch.modules.auth.service;

import com.lotus.particlesearch.common.exception.BizException;
import com.lotus.particlesearch.common.result.ResultCode;
import com.lotus.particlesearch.modules.auth.dto.LoginRequest;
import com.lotus.particlesearch.modules.auth.dto.RefreshRequest;
import com.lotus.particlesearch.modules.auth.dto.TokenResponse;
import com.lotus.particlesearch.security.LoginUser;
import com.lotus.particlesearch.security.UserDetailsServiceImpl;
import com.lotus.particlesearch.security.jwt.JwtAuthenticationFilter;
import com.lotus.particlesearch.security.jwt.JwtProperties;
import com.lotus.particlesearch.security.jwt.JwtTokenProvider;
import io.jsonwebtoken.Claims;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtTokenProvider tokenProvider;
    private final JwtProperties jwtProperties;
    private final UserDetailsServiceImpl userDetailsService;
    private final StringRedisTemplate redisTemplate;

    @Override
    public TokenResponse login(LoginRequest request) {
        try {
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            request.getUsername(), request.getPassword()));
            LoginUser loginUser = (LoginUser) authentication.getPrincipal();
            return buildTokenResponse(loginUser);
        } catch (BadCredentialsException e) {
            throw new BizException(ResultCode.USERNAME_OR_PASSWORD_ERROR);
        } catch (AuthenticationException e) {
            throw new BizException(ResultCode.ACCOUNT_DISABLED);
        }
    }

    @Override
    public TokenResponse refresh(RefreshRequest request) {
        Claims claims = tokenProvider.parse(request.getRefreshToken());
        if (claims == null) {
            throw new BizException(ResultCode.TOKEN_INVALID);
        }
        if (!tokenProvider.isRefreshToken(claims)) {
            throw new BizException(ResultCode.TOKEN_INVALID);
        }
        String username = tokenProvider.getUsername(claims);
        LoginUser loginUser = (LoginUser) userDetailsService.loadUserByUsername(username);
        if (!loginUser.isEnabled()) {
            throw new BizException(ResultCode.ACCOUNT_DISABLED);
        }
        return buildTokenResponse(loginUser);
    }

    @Override
    public void logout(String accessToken) {
        if (accessToken == null) {
            return;
        }
        Claims claims = tokenProvider.parse(accessToken);
        if (claims != null) {
            // 黑名单存活时间 = token 剩余有效期，过期后自动清理
            long ttl = claims.getExpiration().getTime() - new Date().getTime();
            if (ttl > 0) {
                redisTemplate.opsForValue().set(
                        JwtAuthenticationFilter.BLACKLIST_PREFIX + accessToken,
                        "1", ttl, TimeUnit.MILLISECONDS);
            }
        }
    }

    private TokenResponse buildTokenResponse(LoginUser loginUser) {
        String access = tokenProvider.generateAccessToken(
                loginUser.getUserId(), loginUser.getUsername());
        String refresh = tokenProvider.generateRefreshToken(
                loginUser.getUserId(), loginUser.getUsername());
        return new TokenResponse(
                access, refresh,
                jwtProperties.getTokenPrefix().trim(),
                loginUser.getUsername(),
                loginUser.getUser().getNickname(),
                loginUser.getRoleCodes(),
                loginUser.getPermissionCodes());
    }
}
