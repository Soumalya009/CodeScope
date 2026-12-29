package com.codescope.diff;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import org.eclipse.jgit.api.Git;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class DiffServiceTest {

    @TempDir Path dir;

    private String commit(Git git) throws Exception {
        git.add().addFilepattern(".").call();
        return git.commit().setMessage("c").setSign(false)
                .setAuthor("t", "t@example.com").setCommitter("t", "t@example.com").call().name();
    }

    @Test
    void countsChangedLines() throws Exception {
        try (Git git = Git.init().setDirectory(dir.toFile()).call()) {
            Files.writeString(dir.resolve("A.java"), "one\ntwo\n");
            String base = commit(git);
            Files.writeString(dir.resolve("A.java"), "one\nTWO\nthree\n");
            String target = commit(git);

            var change = new DiffService().compare(git.getRepository(), base, target).get(0);

            assertEquals("MODIFY", change.changeType());
            assertEquals(2, change.additions());
            assertEquals(1, change.deletions());
        }
    }

    @Test
    void detectsRenames() throws Exception {
        try (Git git = Git.init().setDirectory(dir.toFile()).call()) {
            Files.writeString(dir.resolve("Old.java"), "one\ntwo\nthree\n");
            String base = commit(git);
            Files.move(dir.resolve("Old.java"), dir.resolve("New.java"));
            git.rm().addFilepattern("Old.java").call();
            String target = commit(git);

            var change = new DiffService().compare(git.getRepository(), base, target).get(0);

            assertEquals("RENAME", change.changeType());
            assertEquals("Old.java", change.oldPath());
            assertEquals("New.java", change.path());
        }
    }
}
