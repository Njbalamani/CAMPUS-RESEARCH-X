package com.campusresearchx.crx.auth;

import com.campusresearchx.crx.audit.AuditService;
import com.campusresearchx.crx.common.ApiException;
import com.campusresearchx.crx.common.BusinessRuleException;
import com.campusresearchx.crx.common.DomainEnums.AppRole;
import com.campusresearchx.crx.common.DomainEnums.AuditAction;
import com.campusresearchx.crx.users.User;
import com.campusresearchx.crx.users.UserDtos;
import com.campusresearchx.crx.users.UserRepository;
import com.campusresearchx.crx.users.UserService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.List;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final RefreshTokenRepository refreshTokenRepository;
    private final UserRepository userRepository;
    private final UserService userService;
    private final AuditService auditService;
    private final long refreshTokenDays;
    private final SecureRandom secureRandom = new SecureRandom();

    public AuthService(AuthenticationManager authenticationManager,
                       JwtService jwtService,
                       RefreshTokenRepository refreshTokenRepository,
                       UserRepository userRepository,
                       UserService userService,
                       AuditService auditService,
                       @Value("${app.jwt.refresh-token-days:7}") long refreshTokenDays) {
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.refreshTokenRepository = refreshTokenRepository;
        this.userRepository = userRepository;
        this.userService = userService;
        this.auditService = auditService;
        this.refreshTokenDays = refreshTokenDays;
    }

    @Transactional
    public AuthDtos.AuthResponse login(AuthDtos.LoginRequest request, String userAgent, String ipAddress) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.email().toLowerCase(), request.password()));
        UserPrincipal principal = (UserPrincipal) authentication.getPrincipal();
        User user = userRepository.findByEmail(principal.getUsername())
                .orElseThrow(() -> new ApiException("User not found", HttpStatus.UNAUTHORIZED));
        userService.recordLogin(user.email);
        String refreshToken = createRefreshToken(user, userAgent, ipAddress);
        auditService.logAs(user.email, AuditAction.LOGIN, "Session", user.id, "Successful login");
        return response(principal, refreshToken);
    }

    @Transactional
    public AuthDtos.AuthResponse refresh(AuthDtos.RefreshRequest request, String userAgent, String ipAddress) {
        RefreshToken stored = refreshTokenRepository.findByTokenHash(hash(request.refreshToken()))
                .orElseThrow(() -> new ApiException("Invalid refresh token", HttpStatus.UNAUTHORIZED));
        if (stored.revoked || stored.expiresAt.isBefore(Instant.now())) {
            throw new ApiException("Refresh token is expired or revoked", HttpStatus.UNAUTHORIZED);
        }
        User user = stored.user;
        if (!user.enabled || user.locked) {
            throw new ApiException("Account is disabled or locked", HttpStatus.UNAUTHORIZED);
        }
        stored.revoked = true;
        stored.revokedAt = Instant.now();
        refreshTokenRepository.save(stored);
        String newToken = createRefreshToken(user, userAgent, ipAddress);
        return response(new UserPrincipal(user), newToken);
    }

    @Transactional
    public void logout(String email, String refreshToken) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ApiException("User not found", HttpStatus.UNAUTHORIZED));
        if (refreshToken != null && !refreshToken.isBlank()) {
            refreshTokenRepository.findByTokenHash(hash(refreshToken)).ifPresent(token -> {
                token.revoked = true;
                token.revokedAt = Instant.now();
                refreshTokenRepository.save(token);
            });
        } else {
            refreshTokenRepository.findByUserEmail(email).forEach(token -> {
                token.revoked = true;
                token.revokedAt = Instant.now();
                refreshTokenRepository.save(token);
            });
        }
        auditService.logAs(user.email, AuditAction.LOGOUT, "Session", user.id, "User logged out");
    }

    @Transactional
    public UserDtos.Summary register(AuthDtos.RegisterRequest request) {
        if (!request.email().toLowerCase().endsWith(".edu") && !request.email().toLowerCase().contains("@")) {
            throw new BusinessRuleException("A valid institutional or collaborator email is required");
        }
        return userService.create(new UserDtos.CreateRequest(request.email(), request.password(), request.fullName(),
                List.of(AppRole.EXTERNAL_RESEARCH_COLLABORATOR)));
    }

    private AuthDtos.AuthResponse response(UserPrincipal principal, String refreshToken) {
        String accessToken = jwtService.generateAccessToken(principal);
        User user = userRepository.findByEmail(principal.getUsername()).orElseThrow(() -> new ApiException("User not found", HttpStatus.UNAUTHORIZED));
        return new AuthDtos.AuthResponse(accessToken, refreshToken, "Bearer", jwtService.accessTokenSeconds(), UserDtos.from(user));
    }

    private String createRefreshToken(User user, String userAgent, String ipAddress) {
        byte[] bytes = new byte[64];
        secureRandom.nextBytes(bytes);
        String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        RefreshToken token = new RefreshToken();
        token.user = user;
        token.tokenHash = hash(rawToken);
        token.expiresAt = Instant.now().plusSeconds(refreshTokenDays * 24 * 60 * 60);
        token.userAgent = userAgent == null ? null : userAgent.substring(0, Math.min(userAgent.length(), 200));
        token.ipAddress = ipAddress;
        refreshTokenRepository.save(token);
        return rawToken;
    }

    private String hash(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return Base64.getEncoder().encodeToString(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }
}
