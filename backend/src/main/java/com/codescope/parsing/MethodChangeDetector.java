package com.codescope.parsing;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class MethodChangeDetector {

    public record MethodChange(String changeType, String type, String signature, String kind) {
    }

    private final JavaSourceParser parser;

    public MethodChangeDetector(JavaSourceParser parser) {
        this.parser = parser;
    }

    /** Pass null for a file that did not exist before, or no longer exists. */
    public List<MethodChange> detect(String before, String after) {
        Map<String, JavaSourceParser.Member> old = before == null ? Map.of() : parser.parse(before);
        Map<String, JavaSourceParser.Member> now = after == null ? Map.of() : parser.parse(after);
        var changes = new ArrayList<MethodChange>();
        now.forEach((key, member) -> {
            var previous = old.get(key);
            // A new or removed class already shows through its members.
            if (previous == null && !member.kind().equals("TYPE")) {
                changes.add(change("ADDED", member));
            } else if (previous != null && !previous.code().equals(member.code())) {
                changes.add(change("MODIFIED", member));
            }
        });
        old.forEach((key, member) -> {
            if (!now.containsKey(key) && !member.kind().equals("TYPE")) {
                changes.add(change("DELETED", member));
            }
        });
        return changes;
    }

    private MethodChange change(String type, JavaSourceParser.Member m) {
        return new MethodChange(type, m.type(), m.signature(), m.kind());
    }
}
