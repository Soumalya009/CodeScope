package com.codescope.risk;

import com.codescope.diff.DiffService.FileChange;
import com.codescope.parsing.ChangedMethodService.FileMethods;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

@Component
public class RiskEngine {

    public static final String VERSION = "heuristic-1.0";

    private static final Pattern SENSITIVE =
            Pattern.compile("auth|security|token|crypt|password|payment|migration");

    public record Reach(String method, int distance) {
    }

    public record Result(int score, String level, List<RiskFactor> factors) {
    }

    public Result assess(List<FileChange> files, List<FileMethods> methods, List<Reach> affected) {
        var code = files.stream()
                .filter(f -> !isTest(f.path()) && !f.path().endsWith(".md")).toList();
        int lines = code.stream().mapToInt(f -> f.additions() + f.deletions()).sum();
        int changed = methods.stream().filter(f -> !isTest(f.path()))
                .mapToInt(f -> f.methods().size()).sum();
        var others = affected.stream().filter(a -> !isTestMethod(a.method())).toList();
        int depth = others.stream().mapToInt(Reach::distance).max().orElse(0);
        long sensitive = code.stream()
                .filter(f -> SENSITIVE.matcher(f.path().toLowerCase(Locale.ROOT)).find()).count();

        var factors = List.of(
                factor("Sensitive area", sensitive > 0 ? 20 : 0, 20,
                        sensitive + " changed files look security or database related"),
                factor("Lines changed", lines / 25, 20, lines + " lines added or removed"),
                factor("Methods affected", others.size() * 2, 20,
                        others.size() + " other methods depend on the change"),
                factor("Files changed", code.size(), 15, code.size() + " code files"),
                factor("Methods changed", changed, 15, changed + " methods"),
                factor("Spread", depth * 2, 10, "Longest chain is " + depth + " steps"));
        int score = factors.stream().mapToInt(RiskFactor::getPoints).sum();
        return new Result(score, level(score), factors);
    }

    static String level(int score) {
        if (score <= 30) return "LOW";
        if (score <= 60) return "MEDIUM";
        return score <= 80 ? "HIGH" : "CRITICAL";
    }

    private static RiskFactor factor(String name, int points, int max, String detail) {
        return new RiskFactor(name, Math.min(points, max), max, detail);
    }

    private static boolean isTest(String path) {
        return path.contains("src/test/") || path.contains(".test.")
                || path.endsWith("Test.java") || path.endsWith("Tests.java");
    }

    private static boolean isTestMethod(String key) {
        String type = key.split("#")[0];
        return type.endsWith("Test") || type.endsWith("Tests");
    }
}
