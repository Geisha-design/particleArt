package com.lotus.particlesearch.security;

import com.lotus.particlesearch.modules.system.entity.SysUser;
import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Spring Security 用户主体，封装用户信息 + 角色 + 权限
 */
@Getter
public class LoginUser implements UserDetails {

    private final SysUser user;
    private final List<String> roleCodes;
    private final List<String> permissionCodes;
    private final Collection<? extends GrantedAuthority> authorities;

    public LoginUser(SysUser user, List<String> roleCodes, List<String> permissionCodes) {
        this.user = user;
        this.roleCodes = roleCodes;
        this.permissionCodes = permissionCodes;
        // 角色以 ROLE_ 前缀注入，权限标识直接注入，hasAuthority / hasRole 均可用
        this.authorities = Stream.concat(
                roleCodes.stream().map(SimpleGrantedAuthority::new),
                permissionCodes.stream().map(SimpleGrantedAuthority::new)
        ).collect(Collectors.toList());
    }

    public Long getUserId() {
        return user.getId();
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return authorities;
    }

    @Override
    public String getPassword() {
        return user.getPassword();
    }

    @Override
    public String getUsername() {
        return user.getUsername();
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return user.getStatus() != null && user.getStatus() == 1;
    }
}
