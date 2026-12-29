package com.codescope.parsing;

import com.github.javaparser.JavaParser;
import com.github.javaparser.ParserConfiguration;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.body.*;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class JavaSourceParser {

    public record Member(String type, String signature, String kind,
                         int startLine, int endLine, String code) {
    }

    /** Returns methods and constructors, keyed by class name and signature. */
    public Map<String, Member> parse(String source) {
        var config = new ParserConfiguration()
                .setLanguageLevel(ParserConfiguration.LanguageLevel.JAVA_21);
        var parsed = new JavaParser(config).parse(source);
        if (!parsed.isSuccessful() || parsed.getResult().isEmpty()) {
            throw new IllegalArgumentException("Could not parse Java source");
        }
        CompilationUnit unit = parsed.getResult().get();
        var members = new LinkedHashMap<String, Member>();
        for (TypeDeclaration<?> type : unit.findAll(TypeDeclaration.class)) {
            String typeName = type.getFullyQualifiedName().orElse(null);
            if (typeName == null) {
                continue; // Local classes are part of the method that contains them.
            }
            for (BodyDeclaration<?> body : type.getMembers()) {
                String signature;
                String kind = "CONSTRUCTOR";
                if (body instanceof CallableDeclaration<?> callable) {
                    signature = callable.getSignature().asString();
                    if (callable instanceof MethodDeclaration) {
                        kind = "METHOD";
                    }
                } else if (body instanceof CompactConstructorDeclaration compact) {
                    signature = "compact " + compact.getNameAsString();
                } else {
                    continue;
                }
                members.put(typeName + "#" + signature, new Member(typeName, signature, kind,
                        body.getBegin().map(p -> p.line).orElse(0),
                        body.getEnd().map(p -> p.line).orElse(0),
                        withoutComments(body)));
            }
        }
        return members;
    }

    private String withoutComments(Node node) {
        Node copy = node.clone();
        copy.getAllContainedComments().forEach(Node::remove);
        copy.removeComment();
        return copy.toString();
    }
}
