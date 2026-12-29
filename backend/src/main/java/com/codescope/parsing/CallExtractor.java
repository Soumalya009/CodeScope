package com.codescope.parsing;

import com.github.javaparser.JavaParser;
import com.github.javaparser.ParserConfiguration;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.body.BodyDeclaration;
import com.github.javaparser.ast.body.CallableDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.ObjectCreationExpr;
import com.github.javaparser.symbolsolver.JavaSymbolSolver;
import com.github.javaparser.symbolsolver.javaparsermodel.JavaParserFacade;
import com.github.javaparser.symbolsolver.resolution.typesolvers.CombinedTypeSolver;
import com.github.javaparser.symbolsolver.resolution.typesolvers.MemoryTypeSolver;
import com.github.javaparser.symbolsolver.resolution.typesolvers.ReflectionTypeSolver;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;
import org.springframework.stereotype.Component;

@Component
public class CallExtractor {

    public record Call(String caller, String callee) {
    }

    public record Result(Set<Call> calls, int unresolved, int skippedFiles) {
    }

    public Result extract(List<String> sources) {
        var memory = new MemoryTypeSolver();
        var solver = new CombinedTypeSolver(new ReflectionTypeSolver(), memory);
        var parser = new JavaParser(new ParserConfiguration()
                .setLanguageLevel(ParserConfiguration.LanguageLevel.JAVA_21)
                .setSymbolResolver(new JavaSymbolSolver(solver)));

        int skipped = 0;
        var units = new ArrayList<CompilationUnit>();
        for (String source : sources) {
            var parsed = parser.parse(source);
            if (parsed.isSuccessful() && parsed.getResult().isPresent()) {
                units.add(parsed.getResult().get());
            } else {
                skipped++;
            }
        }
        // Register every project class first, so calls between files can be resolved.
        var facade = JavaParserFacade.get(solver);
        for (CompilationUnit unit : units) {
            for (TypeDeclaration<?> type : unit.findAll(TypeDeclaration.class)) {
                type.getFullyQualifiedName().ifPresent(
                        name -> memory.addDeclaration(name, facade.getTypeDeclaration(type)));
            }
        }

        var calls = new LinkedHashSet<Call>();
        int[] unresolved = {0};
        for (CompilationUnit unit : units) {
            for (TypeDeclaration<?> type : unit.findAll(TypeDeclaration.class)) {
                for (BodyDeclaration<?> body : type.getMembers()) {
                    String caller = key(body);
                    if (caller == null) {
                        continue;
                    }
                    for (MethodCallExpr call : body.findAll(MethodCallExpr.class)) {
                        add(calls, caller, unresolved,
                                () -> call.resolve().toAst().orElse(null));
                    }
                    for (ObjectCreationExpr call : body.findAll(ObjectCreationExpr.class)) {
                        add(calls, caller, unresolved,
                                () -> call.resolve().toAst().orElse(null));
                    }
                }
            }
        }
        return new Result(calls, unresolved[0], skipped);
    }

    private void add(Set<Call> calls, String caller, int[] unresolved, Supplier<Node> target) {
        try {
            String callee = key(target.get());
            if (callee != null) {
                calls.add(new Call(caller, callee));
            }
        } catch (RuntimeException | StackOverflowError e) {
            unresolved[0]++;
        }
    }

    private String key(Node node) {
        if (node instanceof CallableDeclaration<?> callable
                && callable.getParentNode().orElse(null) instanceof TypeDeclaration<?> type) {
            return type.getFullyQualifiedName()
                    .map(name -> name + "#" + callable.getSignature().asString())
                    .orElse(null);
        }
        return null;
    }
}
