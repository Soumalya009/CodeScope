package com.codescope.common;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void hidesInternalDetails() {
        var problem = handler.unexpected(new RuntimeException("secret detail"));

        assertEquals(500, problem.getStatus());
        assertFalse(problem.getDetail().contains("secret"));
    }

    @Test
    void reportsConflict() {
        var problem = handler.conflict(new DataIntegrityViolationException("duplicate"));

        assertEquals(409, problem.getStatus());
    }
}
