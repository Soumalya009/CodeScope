package com.codescope.parsing;

import static org.junit.jupiter.api.Assertions.*;

import com.codescope.diff.DiffService;
import java.nio.file.Files;
import java.nio.file.Path;
import org.eclipse.jgit.api.Git;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ChangedMethodServiceTest {

    @TempDir Path dir;

    private String commit(Git git, String source) throws Exception {
        Files.writeString(dir.resolve("A.java"), source);
        git.add().addFilepattern(".").call();
        return git.commit().setMessage("c").setSign(false)
                .setAuthor("t", "t@example.com").setCommitter("t", "t@example.com").call().name();
    }

    @Test
    void readsBothVersionsFromGit() throws Exception {
        try (Git git = Git.init().setDirectory(dir.toFile()).call()) {
            String base = commit(git, "class A { int f() { return 1; } }");
            String target = commit(git, "class A { int f() { return 2; } }");
            var files = new DiffService().compare(git.getRepository(), base, target);
            var service = new ChangedMethodService(new MethodChangeDetector(new JavaSourceParser()));

            var result = service.analyse(git.getRepository(), base, target, files);

            assertEquals("f()", result.get(0).methods().get(0).signature());
        }
    }
}
