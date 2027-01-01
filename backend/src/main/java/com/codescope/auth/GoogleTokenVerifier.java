package com.codescope.auth;

import java.util.Optional;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Component;

/** Checks that an ID token was really issued by Google, for this application. */
@Component
class GoogleTokenVerifier {

    record GoogleUser(String subject, String email, String name) {
    }

    private static final Set<String> ISSUERS =
            Set.of("accounts.google.com", "https://accounts.google.com");

    private final String clientId;
    private final NimbusJwtDecoder decoder;

    GoogleTokenVerifier(@Value("${app.google.client-id:}") String clientId) {
        this.clientId = clientId;
        // Google's public keys are downloaded on first use.
        this.decoder = NimbusJwtDecoder
                .withJwkSetUri("https://www.googleapis.com/oauth2/v3/certs").build();
        OAuth2TokenValidator<Jwt> ours = token ->
                ISSUERS.contains(token.getClaimAsString("iss"))
                        && token.getAudience() != null && token.getAudience().contains(clientId)
                        && token.getExpiresAt() != null
                        ? OAuth2TokenValidatorResult.success()
                        : OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token"));
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefault(), ours));
    }

    String clientId() {
        return clientId;
    }

    /** Empty if the token is not valid, or Google cannot vouch for the email address. */
    Optional<GoogleUser> verify(String idToken) {
        if (clientId.isBlank()) {
            return Optional.empty();
        }
        Jwt token;
        try {
            token = decoder.decode(idToken);
        } catch (JwtException e) {
            return Optional.empty();
        }
        String email = token.getClaimAsString("email");
        // Google is only the authority for Gmail and Google Workspace addresses.
        if (email == null || !Boolean.TRUE.equals(token.getClaimAsBoolean("email_verified"))
                || !(email.toLowerCase(java.util.Locale.ROOT).endsWith("@gmail.com")
                        || token.getClaimAsString("hd") != null)) {
            return Optional.empty();
        }
        String name = token.getClaimAsString("name");
        return Optional.of(new GoogleUser(token.getSubject(), email,
                name == null || name.isBlank() ? email : name));
    }
}
