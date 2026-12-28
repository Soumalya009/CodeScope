package com.codescope.admin;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class AdminAccessTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    JwtEncoder encoder;

    private String token(String role) {
        var claims = JwtClaimsSet.builder().issuer("codescope").subject("test")
                .expiresAt(Instant.now().plusSeconds(60))
                .claim("roles", List.of(role)).build();
        var header = JwsHeader.with(MacAlgorithm.HS256).build();
        return "Bearer " + encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    @Test
    void developerIsForbidden() throws Exception {
        mvc.perform(get("/api/admin/users").header("Authorization", token("DEVELOPER")))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminIsAllowed() throws Exception {
        mvc.perform(get("/api/admin/users").header("Authorization", token("ADMIN")))
                .andExpect(status().isOk());
    }
}
