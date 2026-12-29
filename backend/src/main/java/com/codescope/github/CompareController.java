package com.codescope.github;

import com.codescope.diff.DiffService;
import com.codescope.parsing.CallerService;
import com.codescope.parsing.ChangedMethodService;
import java.util.List;
import java.util.UUID;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/repositories/{id}")
class CompareController {

    private final RepositorySession session;
    private final DiffService diffs;
    private final ChangedMethodService methods;
    private final CallerService callers;

    CompareController(RepositorySession session, DiffService diffs,
                      ChangedMethodService methods, CallerService callers) {
        this.session = session;
        this.diffs = diffs;
        this.methods = methods;
        this.callers = callers;
    }

    @GetMapping("/compare")
    List<DiffService.FileChange> compare(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
            @RequestParam String base, @RequestParam String target) {
        return session.open(user(jwt), id, base, target,
                (repo, name) -> diffs.compare(repo, base, target));
    }

    @GetMapping("/changed-methods")
    List<ChangedMethodService.FileMethods> changedMethods(@AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id, @RequestParam String base, @RequestParam String target) {
        return session.open(user(jwt), id, base, target, (repo, name) ->
                methods.analyse(repo, base, target, diffs.compare(repo, base, target)));
    }

    @GetMapping("/callers")
    CallerService.Report callers(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
            @RequestParam String base, @RequestParam String target) {
        return session.open(user(jwt), id, base, target, (repo, name) -> {
            var changed = methods.analyse(repo, base, target, diffs.compare(repo, base, target));
            return callers.report(repo, target, changed);
        });
    }

    private static UUID user(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }
}
