package com.codescope.auth;

import com.codescope.user.User;
import com.codescope.user.UserRepository;
import java.time.Duration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import jakarta.validation.Valid;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api")
public class AuthController {

    private final AuthService auth;
    private final LoginService logins;
    private final UserRepository users;
    private final RefreshTokenService refreshTokens;
    private final LoginLimiter limiter;
    private final GoogleTokenVerifier google;
    private final GoogleAccountService googleAccounts;

    public record GoogleLogin(@jakarta.validation.constraints.NotBlank
                              @jakarta.validation.constraints.Size(max = 4096) String credential) {
    }

    AuthController(AuthService auth, LoginService logins, UserRepository users,
                   RefreshTokenService refreshTokens, LoginLimiter limiter,
                   GoogleTokenVerifier google, GoogleAccountService googleAccounts) {
        this.google = google;
        this.googleAccounts = googleAccounts;
        this.auth = auth;
        this.logins = logins;
        this.users = users;
        this.refreshTokens = refreshTokens;
        this.limiter = limiter;
    }

    @PostMapping("/auth/register")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse register(@Valid @RequestBody RegisterRequest request) {
        return auth.register(request);
    }

    @PostMapping("/auth/login")
    public ResponseEntity<Map<String, String>> login(@Valid @RequestBody LoginRequest request,
            jakarta.servlet.http.HttpServletRequest http) {
        String key = request.email().trim().toLowerCase(java.util.Locale.ROOT)
                + "|" + http.getRemoteAddr();
        limiter.check(key);
        User user;
        try {
            user = logins.authenticate(request);
        } catch (ResponseStatusException e) {
            limiter.fail(key);
            throw e;
        }
        limiter.reset(key);
        http.setAttribute("auditUser", user.getId());
        return session(user, refreshTokens.issue(user.getId()));
    }

    /** The client ID is public. An empty value hides the button. */
    @GetMapping("/auth/google")
    public Map<String, String> googleSettings() {
        return Map.of("clientId", google.clientId());
    }

    @PostMapping("/auth/google")
    public ResponseEntity<Map<String, String>> googleLogin(@Valid @RequestBody GoogleLogin request,
            jakarta.servlet.http.HttpServletRequest http) {
        var verified = google.verify(request.credential())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                        "Google sign-in failed. Use a Gmail or Google Workspace account."));
        User user = googleAccounts.signIn(verified);
        http.setAttribute("auditUser", user.getId());
        return session(user, refreshTokens.issue(user.getId()));
    }

    @PostMapping("/auth/refresh")
    public ResponseEntity<Map<String, String>> refresh(
            @CookieValue(name = "refresh_token", required = false) String token) {
        var rotated = refreshTokens.rotate(token)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        User user = users.findById(rotated.userId()).orElseThrow();
        return session(user, rotated.token());
    }

    @PostMapping("/auth/logout")
    public ResponseEntity<Void> logout(
            @CookieValue(name = "refresh_token", required = false) String token) {
        refreshTokens.revoke(token);
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, cookie("", Duration.ZERO))
                .build();
    }

    private ResponseEntity<Map<String, String>> session(User user, String refreshToken) {
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie(refreshToken, RefreshTokenService.LIFETIME))
                .body(Map.of("accessToken", logins.accessToken(user)));
    }

    private String cookie(String value, Duration age) {
        return ResponseCookie.from("refresh_token", value)
                .httpOnly(true).secure(true).sameSite("Strict")
                .path("/api/auth").maxAge(age).build().toString();
    }
    @GetMapping("/users/me")
    public UserResponse me(@AuthenticationPrincipal Jwt jwt) {
        return users.findById(UUID.fromString(jwt.getSubject()))
                .map(UserResponse::from)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }
}



