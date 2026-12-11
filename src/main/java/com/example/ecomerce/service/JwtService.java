package com.example.ecomerce.service;

import com.example.ecomerce.config.JwtProperties;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;

@Service
public class JwtService {

    private static final String SIGNATURE_ALGORITHM = "HmacSHA256";
    private static final String JWT_ALGORITHM = "HS256";

    private final JwtProperties properties;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public JwtService(JwtProperties properties) {
        this.properties = properties;
    }

    public String generateToken(UserDetails user) {
        String secret = properties.secret();
        if (secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("app.jwt.secret must contain at least 32 bytes");
        }

        Instant issuedAt = Instant.now();
        String header = encodeJson(Map.of("alg", JWT_ALGORITHM, "typ", "JWT"));
        String payload = encodeJson(Map.of(
                "sub", user.getUsername(),
                "iat", issuedAt.getEpochSecond(),
                "exp", issuedAt.plusMillis(properties.expirationMs()).getEpochSecond()));
        String unsignedToken = header + "." + payload;
        return unsignedToken + "." + sign(unsignedToken);
    }

    public boolean isTokenValid(String token) {
        try {
            String[] parts = token.split("\\.", -1);
            if (parts.length != 3) {
                return false;
            }
            JsonNode header = objectMapper.readTree(Base64.getUrlDecoder().decode(parts[0]));
            JsonNode claims = objectMapper.readTree(Base64.getUrlDecoder().decode(parts[1]));
            if (!JWT_ALGORITHM.equals(header.path("alg").asText())
                    || claims.path("sub").asText().isBlank()
                    || !claims.path("exp").canConvertToLong()) {
                return false;
            }
            String unsignedToken = parts[0] + "." + parts[1];
            byte[] expected = Base64.getUrlDecoder().decode(sign(unsignedToken));
            byte[] actual = Base64.getUrlDecoder().decode(parts[2]);
            return MessageDigest.isEqual(expected, actual)
                    && claims.path("exp").asLong() > Instant.now().getEpochSecond();
        } catch (IllegalArgumentException | IOException exception) {
            return false;
        }
    }

    public String getUsernameFromToken(String token) {
        if (!isTokenValid(token)) {
            throw new IllegalArgumentException("Invalid or expired JWT");
        }
        try {
            String payload = token.split("\\.", -1)[1];
            return objectMapper.readTree(Base64.getUrlDecoder().decode(payload))
                    .path("sub").asText();
        } catch (IOException | IllegalArgumentException exception) {
            throw new IllegalArgumentException("Invalid JWT payload", exception);
        }
    }

    private String encodeJson(Map<String, ?> value) {
        try {
            return Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(objectMapper.writeValueAsBytes(value));
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Could not serialize JWT", exception);
        }
    }

    private String sign(String value) {
        try {
            Mac mac = Mac.getInstance(SIGNATURE_ALGORITHM);
            mac.init(new SecretKeySpec(
                    properties.secret().getBytes(StandardCharsets.UTF_8), SIGNATURE_ALGORITHM));
            return Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(mac.doFinal(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException | InvalidKeyException exception) {
            throw new IllegalStateException("Could not sign JWT", exception);
        }
    }
}
