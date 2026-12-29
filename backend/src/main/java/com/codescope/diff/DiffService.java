package com.codescope.diff;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.eclipse.jgit.diff.DiffEntry;
import org.eclipse.jgit.diff.DiffFormatter;
import org.eclipse.jgit.diff.Edit;
import org.eclipse.jgit.lib.ObjectId;
import org.eclipse.jgit.lib.Repository;
import org.eclipse.jgit.revwalk.RevTree;
import org.eclipse.jgit.revwalk.RevWalk;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class DiffService {

    public record FileChange(String changeType, String path, String oldPath,
                             int additions, int deletions, String patch, boolean patchOmitted) {
    }

    public List<FileChange> compare(Repository repo, String baseSha, String targetSha)
            throws IOException {
        try (var walk = new RevWalk(repo);
             var out = new ByteArrayOutputStream();
             var formatter = new DiffFormatter(out)) {
            RevTree base = walk.parseCommit(ObjectId.fromString(baseSha)).getTree();
            RevTree target = walk.parseCommit(ObjectId.fromString(targetSha)).getTree();
            formatter.setRepository(repo);
            formatter.setDetectRenames(true);
            formatter.setBinaryFileThreshold(500_000);

            List<DiffEntry> entries = formatter.scan(base, target);
            if (entries.size() > 300) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Too many changed files.");
            }
            var result = new ArrayList<FileChange>();
            for (DiffEntry entry : entries) {
                int added = 0;
                int deleted = 0;
                for (Edit edit : formatter.toFileHeader(entry).toEditList()) {
                    deleted += edit.getLengthA();
                    added += edit.getLengthB();
                }
                out.reset();
                formatter.format(entry);
                formatter.flush();
                boolean tooBig = out.size() > 100_000;
                var type = entry.getChangeType();
                result.add(new FileChange(type.name(),
                        type == DiffEntry.ChangeType.DELETE ? entry.getOldPath() : entry.getNewPath(),
                        type == DiffEntry.ChangeType.RENAME ? entry.getOldPath() : null,
                        added, deleted,
                        tooBig ? null : out.toString(StandardCharsets.UTF_8), tooBig));
            }
            return result;
        }
    }
}
