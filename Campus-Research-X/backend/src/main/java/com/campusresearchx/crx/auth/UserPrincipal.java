package com.campusresearchx.crx.auth;

import com.campusresearchx.crx.users.User;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

public class UserPrincipal implements UserDetails {

    private final Long id;
    private final String email;
    private final String password;
    private final String fullName;
    private final boolean enabled;
    private final boolean locked;
    private final List<GrantedAuthority> authorities;

    public UserPrincipal(User user) {
        this.id = user.id;
        this.email = user.email;
        this.password = user.passwordHash;
        this.fullName = user.fullName;
        this.enabled = user.enabled;
        this.locked = user.locked;
        this.authorities = user.roles.stream()
                .map(role -> new SimpleGrantedAuthority("ROLE_" + role.name.name()))
                .map(GrantedAuthority.class::cast)
                .toList();
    }

    public Long getId() {
        return id;
    }

    public String getFullName() {
        return fullName;
    }

    public List<String> getRoles() {
        return authorities.stream().map(GrantedAuthority::getAuthority).map(role -> role.replace("ROLE_", "")).toList();
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return authorities;
    }

    @Override
    public String getPassword() {
        return password;
    }

    @Override
    public String getUsername() {
        return email;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return !locked;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return enabled;
    }
}
