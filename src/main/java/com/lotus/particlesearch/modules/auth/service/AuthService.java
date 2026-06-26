package com.lotus.particlesearch.modules.auth.service;

import com.lotus.particlesearch.modules.auth.dto.LoginRequest;
import com.lotus.particlesearch.modules.auth.dto.RefreshRequest;
import com.lotus.particlesearch.modules.auth.dto.TokenResponse;

public interface AuthService {

    /** 登录，返回双 token */
    TokenResponse login(LoginRequest request);

    /** 用 refresh token 换取新的 access token */
    TokenResponse refresh(RefreshRequest request);

    /** 登出，将当前 access token 加入黑名单 */
    void logout(String accessToken);
}
