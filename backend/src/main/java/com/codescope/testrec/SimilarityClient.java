package com.codescope.testrec;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class SimilarityClient {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Match(int candidate, int query, double score) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Response(List<Match> matches) {
    }

    private static final Logger log = LoggerFactory.getLogger(SimilarityClient.class);

    private final RestClient http;

    public SimilarityClient(@Value("${app.ai.url:http://127.0.0.1:8000}") String url) {
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(2));
        factory.setReadTimeout(Duration.ofSeconds(60));
        this.http = RestClient.builder().baseUrl(url).requestFactory(factory).build();
    }

    /** Returns nothing if the AI service is unavailable, so analysis can continue. */
    public List<Match> match(List<String> queries, List<String> candidates) {
        try {
            var response = http.post().uri("/similarity")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("queries", queries, "candidates", candidates))
                    .retrieve().body(Response.class);
            return response == null || response.matches() == null ? List.of() : response.matches();
        } catch (RestClientException e) {
            log.warn("Similarity service unavailable: {}", e.getMessage());
            return List.of();
        }
    }
}
