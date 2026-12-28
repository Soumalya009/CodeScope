package com.codescope.github;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

@Component
class GithubClient {

    record Tokens(String access, String refresh, Instant expiresAt) {
    }

    private final RestClient http;
    private final String clientId;
    private final String clientSecret;

    GithubClient(@Value("${app.github.client-id}") String clientId,
                 @Value("${app.github.client-secret}") String clientSecret) {
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(5));
        factory.setReadTimeout(Duration.ofSeconds(10));
        this.http = RestClient.builder().requestFactory(factory).build();
        this.clientId = clientId;
        this.clientSecret = clientSecret;
    }

    Tokens exchange(String code) {
        var form = new LinkedMultiValueMap<String, String>();
        form.add("client_id", clientId);
        form.add("client_secret", clientSecret);
        form.add("code", code);
        Map<?, ?> body = http.post().uri("https://github.com/login/oauth/access_token")
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .accept(MediaType.APPLICATION_JSON)
                .body(form).retrieve().body(Map.class);
        if (body == null || !(body.get("access_token") instanceof String access)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "GitHub refused the request.");
        }
        Instant expires = body.get("expires_in") instanceof Number n
                ? Instant.now().plusSeconds(n.longValue()) : null;
        return new Tokens(access, (String) body.get("refresh_token"), expires);
    }

    String login(String accessToken) {
        Map<?, ?> body = http.get().uri("https://api.github.com/user")
                .header("Authorization", "Bearer " + accessToken)
                .retrieve().body(Map.class);
        return (String) body.get("login");
    }
}
