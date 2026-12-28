package com.codescope.github;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class TokenCipherTest {

    private final TokenCipher cipher = new TokenCipher("AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=");

    @Test
    void encryptsAndDecrypts() {
        String stored = cipher.encrypt("secret-token", "alice");

        assertFalse(stored.contains("secret-token"));
        assertEquals("secret-token", cipher.decrypt(stored, "alice"));
    }

    @Test
    void anotherOwnerCannotDecrypt() {
        String stored = cipher.encrypt("secret-token", "alice");

        assertThrows(IllegalStateException.class, () -> cipher.decrypt(stored, "bob"));
    }
}
