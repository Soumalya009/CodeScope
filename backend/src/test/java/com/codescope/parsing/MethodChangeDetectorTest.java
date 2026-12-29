package com.codescope.parsing;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class MethodChangeDetectorTest {

    private final MethodChangeDetector detector = new MethodChangeDetector(new JavaSourceParser());

    @Test
    void tellsOverloadedMethodsApart() {
        var changes = detector.detect(
                "class A { void f(int x) {} void f(String s) {} }",
                "class A { void f(int x) {} void f(String s) { s.trim(); } }");

        assertEquals(1, changes.size());
        assertEquals("f(String)", changes.get(0).signature());
        assertEquals("MODIFIED", changes.get(0).changeType());
    }

    @Test
    void ignoresCommentsAndSpacing() {
        var changes = detector.detect(
                "class A { int f() { return 1; } }",
                "class A {\n  /** Docs */\n  int f() {\n    // note\n    return 1;\n  }\n}");

        assertTrue(changes.isEmpty());
    }

    @Test
    void findsAddedMethodsInNestedClasses() {
        var changes = detector.detect(
                "package p; class A { static class B {} }",
                "package p; class A { static class B { void g() {} } }");

        assertEquals("p.A.B", changes.get(0).type());
        assertEquals("ADDED", changes.get(0).changeType());
    }

    @Test
    void rejectsBrokenSource() {
        assertThrows(IllegalArgumentException.class, () -> detector.detect(null, "class {"));
    }
}
