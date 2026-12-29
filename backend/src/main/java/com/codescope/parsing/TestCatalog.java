package com.codescope.parsing;

import com.github.javaparser.JavaParser;
import com.github.javaparser.ParserConfiguration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Finds the JUnit test methods that exist in the source code. */
final class TestCatalog {

    private static final Set<String> MARKERS =
            Set.of("Test", "ParameterizedTest", "RepeatedTest", "TestFactory");

    private TestCatalog() {
    }

    static Set<String> find(List<String> sources) {
        var parser = new JavaParser(new ParserConfiguration()
                .setLanguageLevel(ParserConfiguration.LanguageLevel.JAVA_21));
        var tests = new LinkedHashSet<String>();
        for (String source : sources) {
            parser.parse(source).getResult().ifPresent(unit -> {
                for (MethodDeclaration method : unit.findAll(MethodDeclaration.class)) {
                    boolean isTest = method.getAnnotations().stream()
                            .anyMatch(a -> MARKERS.contains(a.getName().getIdentifier()));
                    if (isTest && method.getParentNode().orElse(null)
                            instanceof TypeDeclaration<?> type) {
                        type.getFullyQualifiedName().ifPresent(name ->
                                tests.add(name + "#" + method.getSignature().asString()));
                    }
                }
            });
        }
        return tests;
    }
}
