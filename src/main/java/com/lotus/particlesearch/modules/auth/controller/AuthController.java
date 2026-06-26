package com.lotus.particlesearch.modules.auth.controller;

import com.lotus.particlesearch.common.result.R;
import com.lotus.particlesearch.modules.auth.dto.LoginRequest;
import com.lotus.particlesearch.modules.auth.dto.RefreshRequest;
import com.lotus.particlesearch.modules.auth.dto.TokenResponse;
import com.lotus.particlesearch.modules.auth.service.AuthService;
import com.lotus.particlesearch.security.jwt.JwtProperties;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

@Tag(name = "认证管理", description = "登录 / 刷新令牌 / 登出")
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final JwtProperties jwtProperties;

    @Operation(summary = "登录")
    @PostMapping("/login")
    public R<TokenResponse> login(@Valid @RequestBody LoginRequest request) {
        return R.success(authService.login(request));
    }

    @Operation(summary = "刷新令牌")
    @PostMapping("/refresh")
    public R<TokenResponse> refresh(@Valid @RequestBody RefreshRequest request) {
        return R.success(authService.refresh(request));
    }

    @Operation(summary = "登出")
    @PostMapping("/logout")
    public R<Void> logout(HttpServletRequest request) {
        authService.logout(resolveToken(request));
        return R.success();
    }

    private String resolveToken(HttpServletRequest request) {
        String bearer = request.getHeader(jwtProperties.getHeader());
        if (StringUtils.hasText(bearer) && bearer.startsWith(jwtProperties.getTokenPrefix())) {
            return bearer.substring(jwtProperties.getTokenPrefix().length());
        }
        return null;
    }
}
