package com.codescope.parsing;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class TestCatalogTest {

    @Test
    void findsOnlyAnnotatedTestMethods() {
        var tests = TestCatalog.find(List.of(
                "package p; class ATest { @Test void works() {} void helper() {} }"));

        assertEquals(Set.of("p.ATest#works()"), tests);
    }
}
