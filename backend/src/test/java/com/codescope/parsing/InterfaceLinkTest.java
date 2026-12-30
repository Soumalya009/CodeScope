package com.codescope.parsing;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

class InterfaceLinkTest {

    private final CallExtractor extractor = new CallExtractor();

    @Test
    void linksInterfaceMethodsToImplementations() {
        var calls = extractor.extract(List.of(
                "package p; interface Payment { void pay(int amount); }",
                "package p; class Card implements Payment { public void pay(int amount) {} }"))
                .calls();

        assertTrue(calls.contains(new CallExtractor.Call("p.Payment#pay(int)", "p.Card#pay(int)")));
    }

    @Test
    void looksThroughAClassThatDoesNotOverride() {
        var calls = extractor.extract(List.of(
                "package p; class A { void go() {} }",
                "package p; class B extends A {}",
                "package p; class C extends B { void go() {} }"))
                .calls();

        assertTrue(calls.contains(new CallExtractor.Call("p.A#go()", "p.C#go()")));
    }
}
