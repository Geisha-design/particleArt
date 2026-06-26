package com.lotus.particlesearch.security;

import com.lotus.particlesearch.modules.system.entity.SysUser;
import com.lotus.particlesearch.modules.system.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 根据用户名加载用户及其角色/权限
 */
@Service
@RequiredArgsConstructor
public class UserDetailsServiceImpl implements UserDetailsService {

    private final SysUserMapper sysUserMapper;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        SysUser user = sysUserMapper.selectByUsername(username);
        if (user == null) {
            throw new UsernameNotFoundException("用户不存在: " + username);
        }
        List<String> roles = sysUserMapper.selectRoleCodes(user.getId());
        List<String> permissions = sysUserMapper.selectPermissionCodes(user.getId());
        return new LoginUser(user, roles, permissions);
    }
}
