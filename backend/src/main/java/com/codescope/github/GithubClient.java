package com.codescope.github;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

@Component
class GithubClient {

    record Tokens(String access, String refresh, Instant expiresAt) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Repo(long id, @JsonProperty("full_name") String fullName,
                @JsonProperty("private") boolean isPrivate,
                @JsonProperty("default_branch") String defaultBranch, String language) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Installation(long id) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Installations(List<Installation> installations) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Repos(List<Repo> repositories) {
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
        form.add("code", code);
        return requestTokens(form);
    }

    Tokens refresh(String refreshToken) {
        var form = new LinkedMultiValueMap<String, String>();
        form.add("grant_type", "refresh_token");
        form.add("refresh_token", refreshToken);
        return requestTokens(form);
    }

    private Tokens requestTokens(MultiValueMap<String, String> form) {
        form.add("client_id", clientId);
        form.add("client_secret", clientSecret);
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
        return (String) get(accessToken, "https://api.github.com/user", Map.class).get("login");
    }

    List<Repo> repositories(String accessToken) {
        var result = new ArrayList<Repo>();
        var found = get(accessToken, "https://api.github.com/user/installations?per_page=100",
                Installations.class);
        for (Installation installation : found.installations()) {
            // At most 1,000 repositories per installation.
            for (int page = 1; page <= 10; page++) {
                var repos = get(accessToken, "https://api.github.com/user/installations/"
                        + installation.id() + "/repositories?per_page=100&page=" + page,
                        Repos.class).repositories();
                result.addAll(repos);
                if (repos.size() < 100) {
                    break;
                }
            }
        }
        return result;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Branch(String name) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Author(String name, Instant date) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Detail(String message, Author author) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Commit(String sha, Detail commit) {
    }

    List<Branch> branches(String accessToken, String fullName) {
        return List.of(http.get()
                .uri("https://api.github.com/repos/" + fullName + "/branches?per_page=100")
                .header("Authorization", "Bearer " + accessToken)
                .retrieve().body(Branch[].class));
    }

    List<Commit> commits(String accessToken, String fullName, String branch, int page) {
        return List.of(http.get()
                .uri("https://api.github.com/repos/" + fullName
                        + "/commits?sha={branch}&per_page=20&page={page}", branch, page)
                .header("Authorization", "Bearer " + accessToken)
                .retrieve().body(Commit[].class));
    }
    long sizeKb(String accessToken, String fullName) {
        var body = get(accessToken, "https://api.github.com/repos/" + fullName, Map.class);
        return ((Number) body.get("size")).longValue();
    }
    private <T> T get(String accessToken, String url, Class<T> type) {
        return http.get().uri(url)
                .header("Authorization", "Bearer " + accessToken)
                .retrieve().body(type);
    }
}


