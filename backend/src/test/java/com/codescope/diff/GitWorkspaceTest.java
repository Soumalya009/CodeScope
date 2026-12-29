package com.codescope.diff;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class GitWorkspaceTest {

    @TempDir Path dir;

    @Test
    void deletesOnlyTheChosenCopy() throws Exception {
        UUID removed = UUID.randomUUID();
        Path copy = Files.createDirectories(dir.resolve(removed + ".git/objects"));
        Files.writeString(copy.resolve("data"), "x");
        Path other = Files.createDirectories(dir.resolve(UUID.randomUUID() + ".git"));

        new GitWorkspace(dir.toString()).delete(removed);

        assertFalse(Files.exists(dir.resolve(removed + ".git")));
        assertTrue(Files.exists(other));
    }
}
