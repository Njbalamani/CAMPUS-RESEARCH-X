package com.campusresearchx.crx.auth;

import com.campusresearchx.crx.users.UserDtos;
import com.campusresearchx.crx.users.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final UserService userService;

    public AuthController(AuthService authService, UserService userService) {
        this.authService = authService;
        this.userService = userService;
    }

    @PostMapping("/login")
    public AuthDtos.AuthResponse login(@Valid @RequestBody AuthDtos.LoginRequest request, HttpServletRequest servletRequest) {
        return authService.login(request, servletRequest.getHeader("User-Agent"), clientIp(servletRequest));
    }

    @PostMapping("/register")
    public UserDtos.Summary register(@Valid @RequestBody AuthDtos.RegisterRequest request) {
        return authService.register(request);
    }

    @PostMapping("/refresh")
    public AuthDtos.AuthResponse refresh(@Valid @RequestBody AuthDtos.RefreshRequest request, HttpServletRequest servletRequest) {
        return authService.refresh(request, servletRequest.getHeader("User-Agent"), clientIp(servletRequest));
    }

    @PostMapping("/logout")
    public void logout(@RequestBody(required = false) AuthDtos.LogoutRequest request, Authentication authentication) {
        authService.logout(authentication.getName(), request == null ? null : request.refreshToken());
    }

    @GetMapping("/me")
    public UserDtos.Summary me(Authentication authentication) {
        return userService.findByEmail(authentication.getName());
    }

    private String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        return forwarded == null ? request.getRemoteAddr() : forwarded.split(",")[0].trim();
    }
}
