package com.codescope.auth;

import com.codescope.user.User;
import com.codescope.user.UserRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/auth")
public class PasswordResetController {

    public record Forgot(@NotBlank @Size(max = 254) String email) {
    }

    public record Reset(@NotBlank @Size(max = 100) String token,
                        @NotBlank @Size(min = 8, max = 72) String newPassword) {
    }

    private static final Logger log = LoggerFactory.getLogger(PasswordResetController.class);

    private final UserRepository users;
    private final PasswordEncoder passwords;
    private final RefreshTokenRepository refreshTokens;
    private final JdbcClient jdbc;
    private final ObjectProvider<JavaMailSender> mail;
    private final String publicUrl;
    private final String from;
    private final SecureRandom random = new SecureRandom();

    PasswordResetController(UserRepository users, PasswordEncoder passwords,
                            RefreshTokenRepository refreshTokens, JdbcClient jdbc,
                            ObjectProvider<JavaMailSender> mail,
                            @Value("${app.public-url:http://localhost:5173}") String publicUrl,
                            @Value("${app.mail.from:}") String from) {
        this.users = users;
        this.passwords = passwords;
        this.refreshTokens = refreshTokens;
        this.jdbc = jdbc;
        this.mail = mail;
        this.publicUrl = publicUrl;
        this.from = from;
    }

    /** Always answers the same way, so it does not reveal which emails have accounts. */
    @PostMapping("/forgot-password")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void forgot(@Valid @RequestBody Forgot request) {
        users.findByEmail(request.email().trim().toLowerCase(Locale.ROOT)).ifPresent(user -> {
            byte[] bytes = new byte[32];
            random.nextBytes(bytes);
            String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
            jdbc.sql("INSERT INTO password_reset_tokens (token_hash, user_id, expires_at) "
                            + "VALUES (:hash, :user, now() + interval '30 minutes')")
                    .param("hash", hash(token))
                    .param("user", user.getId())
                    .update();
            // The part after # is never sent to a server, so the token stays out of access logs.
            send(user, publicUrl + "/reset-password#" + token);
        });
    }

    @PostMapping("/reset-password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void reset(@Valid @RequestBody Reset request) {
        if (request.newPassword().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password is too long.");
        }
        // One statement, so a link cannot be used twice even by two requests at once.
        UUID id = jdbc.sql("UPDATE password_reset_tokens SET used_at = now() "
                        + "WHERE token_hash = :hash AND used_at IS NULL AND expires_at > now() "
                        + "RETURNING user_id")
                .param("hash", hash(request.token()))
                .query(UUID.class)
                .optional()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "This link is invalid or has expired."));
        jdbc.sql("UPDATE password_reset_tokens SET used_at = now() "
                        + "WHERE user_id = :user AND used_at IS NULL")
                .param("user", id)
                .update();
        users.findById(id).orElseThrow().changePasswordHash(passwords.encode(request.newPassword()));
        // Sign out every device.
        refreshTokens.revokeAll(id, Instant.now());
    }

    private void send(User user, String link) {
        JavaMailSender sender = mail.getIfAvailable();
        if (sender == null) {
            // For local development only: anyone who can read the log can use the link.
            log.warn("Email is not set up. Password reset link for {}: {}", user.getEmail(), link);
            return;
        }
        var message = new SimpleMailMessage();
        if (!from.isBlank()) {
            message.setFrom(from);
        }
        message.setTo(user.getEmail());
        message.setSubject("Reset your CodeScope password");
        message.setText("Open this link within 30 minutes to choose a new password:\n\n" + link
                + "\n\nIf you did not ask for this, ignore this email.");
        // Sent in the background, so the reply time does not show whether the account exists.
        CompletableFuture.runAsync(() -> sender.send(message)).exceptionally(error -> {
            log.error("Could not send the password reset email", error);
            return null;
        });
    }

    private static String hash(String token) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
