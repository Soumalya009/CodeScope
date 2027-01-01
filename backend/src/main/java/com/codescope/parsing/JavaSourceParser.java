package com.codescope.parsing;

import com.github.javaparser.JavaParser;
import com.github.javaparser.ParserConfiguration;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.NodeList;
import com.github.javaparser.ast.body.FieldDeclaration;
import com.github.javaparser.ast.body.VariableDeclarator;
import com.github.javaparser.ast.body.*;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class JavaSourceParser {

    public record Member(String type, String signature, String kind,
                         int startLine, int endLine, String code) {
    }

    /** Returns methods, constructors, fields and class headers, keyed by class and signature. */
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
            // The class line itself: annotations, modifiers, parents and enum constants.
            TypeDeclaration<?> header = (TypeDeclaration<?>) type.clone();
            header.setMembers(new NodeList<>());
            add(members, typeName, "declaration", "TYPE", type, header);
            for (BodyDeclaration<?> body : type.getMembers()) {
                if (body instanceof FieldDeclaration field) {
                    for (VariableDeclarator variable : field.getVariables()) {
                        FieldDeclaration single = field.clone();
                        single.setVariables(new NodeList<>(variable.clone()));
                        add(members, typeName, "field " + variable.getNameAsString(), "FIELD",
                                field, single);
                    }
                    continue;
                }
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
                add(members, typeName, signature, kind, body, body);
            }
        }
        return members;
    }

    /** Lines come from the original node, the compared text from the (possibly trimmed) copy. */
    private void add(Map<String, Member> members, String type, String signature, String kind,
                     Node original, Node compared) {
        members.put(type + "#" + signature, new Member(type, signature, kind,
                original.getBegin().map(p -> p.line).orElse(0),
                original.getEnd().map(p -> p.line).orElse(0),
                withoutComments(compared)));
    }

    private String withoutComments(Node node) {
        Node copy = node.clone();
        copy.getAllContainedComments().forEach(Node::remove);
        copy.removeComment();
        return copy.toString();
    }
}
