package com.codescope.github;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
class TokenCipher {

    private final byte[] key;
    private final SecureRandom random = new SecureRandom();

    TokenCipher(@Value("${app.github.token-key}") String base64Key) {
        this.key = Base64.getDecoder().decode(base64Key);
    }

    // The owner is checked on decryption, so a token cannot be moved to another user.
    String encrypt(String plain, String owner) {
        byte[] iv = new byte[12];
        random.nextBytes(iv);
        byte[] data = run(Cipher.ENCRYPT_MODE, iv, plain.getBytes(StandardCharsets.UTF_8), owner);
        return Base64.getEncoder().encodeToString(
                ByteBuffer.allocate(iv.length + data.length).put(iv).put(data).array());
    }

    String decrypt(String stored, String owner) {
        ByteBuffer buffer = ByteBuffer.wrap(Base64.getDecoder().decode(stored));
        byte[] iv = new byte[12];
        buffer.get(iv);
        byte[] data = new byte[buffer.remaining()];
        buffer.get(data);
        return new String(run(Cipher.DECRYPT_MODE, iv, data, owner), StandardCharsets.UTF_8);
    }

    private byte[] run(int mode, byte[] iv, byte[] input, String owner) {
        if (key.length != 32) {
            throw new IllegalStateException("GITHUB_TOKEN_KEY must be 32 bytes");
        }
        try {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(mode, new SecretKeySpec(key, "AES"), new GCMParameterSpec(128, iv));
            cipher.updateAAD(owner.getBytes(StandardCharsets.UTF_8));
            return cipher.doFinal(input);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Token encryption failed", e);
        }
    }
}
