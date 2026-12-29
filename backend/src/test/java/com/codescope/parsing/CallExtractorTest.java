package com.codescope.parsing;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class CallExtractorTest {

    private final CallExtractor extractor = new CallExtractor();

    @Test
    void linksCallsBetweenFilesAndPicksTheRightOverload() {
        var result = extractor.extract(List.of(
                "package p; class A { void a(B b) { b.run(1); } }",
                "package p; class B { void run(int x) {} void run(String s) {} }"));

        assertEquals(Set.of(new CallExtractor.Call("p.A#a(B)", "p.B#run(int)")), result.calls());
    }

    @Test
    void linksConstructorCalls() {
        var result = extractor.extract(List.of(
                "package p; class A { void a() { new B(); } }",
                "package p; class B { B() {} }"));

        assertTrue(result.calls().contains(new CallExtractor.Call("p.A#a()", "p.B#B()")));
    }

    @Test
    void countsWhatItCannotResolve() {
        var result = extractor.extract(List.of("class C { void c() { Missing.go(); } }"));

        assertTrue(result.calls().isEmpty());
        assertEquals(1, result.unresolved());
    }
}
