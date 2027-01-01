package com.codescope.risk;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.codescope.diff.DiffService.FileChange;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class RiskEngineTest {

    private final RiskEngine engine = new RiskEngine();

    private FileChange file(String path, int lines) {
        return new FileChange("MODIFY", path, null, lines, 0, "", false);
    }

    @Test
    void noChangeScoresZero() {
        var result = engine.assess(List.of(), List.of(), List.of());

        assertEquals(0, result.score());
        assertEquals("LOW", result.level());
    }

    @Test
    void testFilesDoNotRaiseTheScore() {
        var result = engine.assess(
                List.of(file("src/test/java/AuthTest.java", 900)), List.of(), List.of());

        assertEquals(0, result.score());
    }

    @Test
    void addsUpAndCapsEachFactor() {
        var files = IntStream.range(0, 30)
                .mapToObj(i -> file("src/main/java/auth/A" + i + ".java", 100)).toList();
        var affected = IntStream.range(0, 30)
                .mapToObj(i -> new RiskEngine.Reach("p.S" + i + "#run()", 5)).toList();

        var result = engine.assess(files, List.of(), affected);

        assertEquals(85, result.score());
        assertEquals("CRITICAL", result.level());
    }

    @Test
    void matchesSensitiveWordsOnly() {
        for (String path : List.of("src/main/java/auth/Login.java", "AuthService.java",
                "OAuth2Client.java", "Authorization.java", "TokenCipher.java",
                "PasswordEncoder.java", "Encryption.java", "db/migration/V1__create_users.sql")) {
            assertTrue(RiskEngine.isSensitive(path), path);
        }
        for (String path : List.of("AuthorService.java", "Authority.java", "Tokenizer.java")) {
            assertFalse(RiskEngine.isSensitive(path), path);
        }
    }

    @Test
    void levelsFollowTheSpecifiedRanges() {
        assertEquals("LOW", RiskEngine.level(30));
        assertEquals("MEDIUM", RiskEngine.level(31));
        assertEquals("HIGH", RiskEngine.level(61));
        assertEquals("CRITICAL", RiskEngine.level(81));
    }
}
