package com.codescope.auth;

import com.codescope.user.User;
import com.codescope.user.UserRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/users/me")
public class ProfileController {

    public record NameChange(@NotBlank @Size(max = 100) String displayName) {
    }

    public record PasswordChange(@NotBlank @Size(max = 72) String currentPassword,
                                 @NotBlank @Size(min = 8, max = 72) String newPassword) {
    }

    private final UserRepository users;
    private final PasswordEncoder passwords;
    private final RefreshTokenRepository refreshTokens;
    private final LoginLimiter limiter;

    ProfileController(UserRepository users, PasswordEncoder passwords,
                      RefreshTokenRepository refreshTokens, LoginLimiter limiter) {
        this.users = users;
        this.passwords = passwords;
        this.refreshTokens = refreshTokens;
        this.limiter = limiter;
    }

    @PutMapping
    @Transactional
    public UserResponse rename(@AuthenticationPrincipal Jwt jwt,
                               @Valid @RequestBody NameChange request) {
        User user = current(jwt);
        user.rename(request.displayName().trim());
        return UserResponse.from(user);
    }

    @PutMapping("/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void password(@AuthenticationPrincipal Jwt jwt,
                         @Valid @RequestBody PasswordChange request) {
        User user = current(jwt);
        String key = "password|" + user.getId();
        limiter.check(key);
        if (!passwords.matches(request.currentPassword(), user.getPasswordHash())) {
            limiter.fail(key);
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Current password is wrong.");
        }
        if (request.newPassword().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password is too long.");
        }
        limiter.reset(key);
        user.changePasswordHash(passwords.encode(request.newPassword()));
        refreshTokens.revokeAll(user.getId(), Instant.now());
    }

    private User current(Jwt jwt) {
        return users.findById(UUID.fromString(jwt.getSubject()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }
}
