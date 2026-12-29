package com.codescope.analysis;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/analysis")
public class AnalysisController {

    public record NewAnalysis(@NotNull UUID repositoryId, @NotBlank String base,
                              @NotBlank String target) {
    }

    public record Summary(UUID id, String repository, String baseSha, String targetSha,
                          Instant createdAt, int changedCount, int affectedCount) {
        static Summary of(ImpactAnalysis a) {
            return new Summary(a.getId(), a.getRepositoryName(), a.getBaseSha(), a.getTargetSha(),
                    a.getCreatedAt(), a.getChangedCount(), a.getAffectedCount());
        }
    }

    public record Affected(String method, int distance, int reach, String path) {
    }

    public record Detail(Summary summary, List<String> changedMethods, List<Affected> affected,
                         int unresolved, int skippedFiles) {
        static Detail of(ImpactAnalysis a) {
            return new Detail(Summary.of(a), List.copyOf(a.getChangedMethods()),
                    a.getAffected().stream().map(c -> new Affected(
                            c.getMethod(), c.getDistance(), c.getReach(), c.getPath())).toList(),
                    a.getUnresolved(), a.getSkippedFiles());
        }
    }

    private final AnalysisService service;
    private final ImpactAnalysisRepository analyses;

    public AnalysisController(AnalysisService service, ImpactAnalysisRepository analyses) {
        this.service = service;
        this.analyses = analyses;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Detail create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody NewAnalysis request) {
        return Detail.of(service.run(user(jwt), request.repositoryId(),
                request.base(), request.target()));
    }

    @GetMapping
    public PagedModel<Summary> list(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        var request = PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, 100));
        return new PagedModel<>(analyses.findByUserIdOrderByCreatedAtDesc(user(jwt), request)
                .map(Summary::of));
    }

    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    public Detail one(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return analyses.findByIdAndUserId(id, user(jwt)).map(Detail::of)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private static UUID user(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }
}
