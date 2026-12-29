package com.codescope.parsing;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.codescope.graph.DependencyGraph;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.eclipse.jgit.api.Git;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class CallerServiceTest {

    @TempDir Path dir;

    @Test
    void findsDirectAndIndirectImpact() throws Exception {
        try (Git git = Git.init().setDirectory(dir.toFile()).call()) {
            Files.writeString(dir.resolve("A.java"), "class A { void a(B b) { b.run(new C()); } }");
            Files.writeString(dir.resolve("B.java"), "class B { void run(C c) { c.go(); } }");
            Files.writeString(dir.resolve("C.java"), "class C { void go() {} }");
            git.add().addFilepattern(".").call();
            String sha = git.commit().setMessage("c").setSign(false)
                    .setAuthor("t", "t@example.com").setCommitter("t", "t@example.com")
                    .call().name();
            var changed = List.of(new ChangedMethodService.FileMethods("C.java", List.of(
                    new MethodChangeDetector.MethodChange("MODIFIED", "C", "go()", "METHOD")),
                    true));

            var report = new CallerService(new CallExtractor(), new DependencyGraph())
                    .report(git.getRepository(), sha, changed);

            assertEquals(2, report.impacts().size());
            assertEquals(List.of("A#a(B)", "B#run(C)", "C#go()"),
                    report.impacts().get(1).path());
        }
    }
}
