package com.example.ecomerce.service;

import com.example.ecomerce.config.JwtProperties;
import com.example.ecomerce.model.User;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JwtServiceTest {

    private static final String SECRET = "a-test-secret-that-is-at-least-32-bytes-long";
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void generatesHs256TokenWithUserAndExpirationClaims() throws Exception {
        JwtService jwtService = new JwtService(new JwtProperties(SECRET, 600_000));
        User user = new User();
        user.setUsername("alice");

        String[] parts = jwtService.generateToken(user).split("\\.");

        assertEquals(3, parts.length);
        Map<?, ?> header = objectMapper.readValue(decode(parts[0]), Map.class);
        Map<?, ?> claims = objectMapper.readValue(decode(parts[1]), Map.class);
        assertEquals("HS256", header.get("alg"));
        assertEquals("JWT", header.get("typ"));
        assertEquals("alice", claims.get("sub"));
        assertEquals(600L, ((Number) claims.get("exp")).longValue() - ((Number) claims.get("iat")).longValue());
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        byte[] expectedSignature = mac.doFinal((parts[0] + "." + parts[1]).getBytes(StandardCharsets.UTF_8));
        byte[] actualSignature = Base64.getUrlDecoder().decode(parts[2]);
        org.junit.jupiter.api.Assertions.assertTrue(MessageDigest.isEqual(expectedSignature, actualSignature));
    }

    @Test
    void refusesToGenerateTokenWithoutAStrongSecret() {
        JwtService jwtService = new JwtService(new JwtProperties("too-short", 600_000));
        User user = new User();
        user.setUsername("alice");

        assertThrows(IllegalStateException.class, () -> jwtService.generateToken(user));
    }

    private byte[] decode(String value) {
        return Base64.getUrlDecoder().decode(value.getBytes(StandardCharsets.UTF_8));
    }
}
