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
class CompareController {

    record Overview(List<DiffService.FileChange> files,
                    List<ChangedMethodService.FileMethods> methods,
                    CallerService.Report impact) {
    }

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

    @GetMapping("/api/repositories/{id}/overview")
    Overview overview(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
            @RequestParam String base, @RequestParam String target) {
        return session.open(UUID.fromString(jwt.getSubject()), id, base, target, (repo, name) -> {
            var files = diffs.compare(repo, base, target);
            var changed = methods.analyse(repo, base, target, files);
            return new Overview(files, changed, callers.report(repo, base, target, changed));
        });
    }
}
