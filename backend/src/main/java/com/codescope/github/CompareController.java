package com.codescope.github;

import com.codescope.diff.DiffService;
import com.codescope.parsing.CallerService;
import com.codescope.parsing.ChangedMethodService;
import com.codescope.risk.RiskEngine;
import java.util.List;
import java.util.UUID;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
class CompareController {

    record Overview(List<DiffService.FileChange> files,
                    List<ChangedMethodService.FileMethods> methods,
                    CallerService.Report impact,
                    RiskEngine.Result risk) {
    }

    private final ComparisonService comparisons;
    private final RiskEngine riskEngine;

    CompareController(ComparisonService comparisons, RiskEngine riskEngine) {
        this.comparisons = comparisons;
        this.riskEngine = riskEngine;
    }

    @GetMapping("/api/repositories/{id}/overview")
    Overview overview(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
            @RequestParam String base, @RequestParam String target) {
        var result = comparisons.compare(UUID.fromString(jwt.getSubject()), id, base, target);
        var reach = result.impact().impacts().stream()
                .map(i -> new RiskEngine.Reach(i.method(), i.distance())).toList();
        return new Overview(result.files(), result.methods(), result.impact(),
                riskEngine.assess(result.files(), result.methods(), reach));
    }
}
