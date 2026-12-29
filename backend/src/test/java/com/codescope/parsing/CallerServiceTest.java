package com.codescope.parsing;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.eclipse.jgit.api.Git;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class CallerServiceTest {

    @TempDir Path dir;

    @Test
    void listsDirectCallersOfAChangedMethod() throws Exception {
        try (Git git = Git.init().setDirectory(dir.toFile()).call()) {
            Files.writeString(dir.resolve("A.java"), "class A { void a(B b) { b.run(); } }");
            Files.writeString(dir.resolve("B.java"), "class B { void run() {} }");
            git.add().addFilepattern(".").call();
            String sha = git.commit().setMessage("c").setSign(false)
                    .setAuthor("t", "t@example.com").setCommitter("t", "t@example.com")
                    .call().name();
            var changed = List.of(new ChangedMethodService.FileMethods("B.java", List.of(
                    new MethodChangeDetector.MethodChange("MODIFIED", "B", "run()", "METHOD")),
                    true));

            var report = new CallerService(new CallExtractor())
                    .report(git.getRepository(), sha, changed);

            assertEquals(List.of("A#a(B)"), report.methods().get(0).callers());
        }
    }
}
