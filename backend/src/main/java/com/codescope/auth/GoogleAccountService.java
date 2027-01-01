package com.codescope.auth;

import com.codescope.user.User;
import com.codescope.user.UserRepository;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
class GoogleAccountService {

    private final UserRepository users;
    private final PasswordEncoder passwords;
    private final RefreshTokenRepository refreshTokens;
    private final SecureRandom random = new SecureRandom();

    GoogleAccountService(UserRepository users, PasswordEncoder passwords,
                         RefreshTokenRepository refreshTokens) {
        this.users = users;
        this.passwords = passwords;
        this.refreshTokens = refreshTokens;
    }

    @Transactional
    public User signIn(GoogleTokenVerifier.GoogleUser google) {
        var linked = users.findByGoogleSubject(google.subject());
        if (linked.isPresent()) {
            return linked.get();
        }
        String email = google.email().trim().toLowerCase(Locale.ROOT);
        var existing = users.findByEmail(email);
        if (existing.isPresent()) {
            User user = existing.get();
            if (user.getGoogleSubject() != null) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "This email is linked to a different Google account.");
            }
            // Registration does not check email ownership, so someone else may have set
            // the password. Replace it and sign out every device before linking.
            user.changePasswordHash(unusablePassword());
            user.linkGoogle(google.subject());
            refreshTokens.revokeAll(user.getId(), Instant.now());
            return user;
        }
        String name = google.name();
        User user = new User(email, unusablePassword(),
                name.length() > 100 ? name.substring(0, 100) : name);
        user.linkGoogle(google.subject());
        return users.saveAndFlush(user);
    }

    /** A random password nobody knows. "Forgot password" can set a real one later. */
    private String unusablePassword() {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        return passwords.encode(Base64.getUrlEncoder().withoutPadding().encodeToString(bytes));
    }
}
