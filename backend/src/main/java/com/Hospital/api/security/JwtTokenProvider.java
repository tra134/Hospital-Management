package com.Hospital.api.security;

import com.Hospital.api.security.CustomUserDetails;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Component
public class JwtTokenProvider {

    private final SecretKey signingKey;
    private final long jwtExpirationMs;

    public JwtTokenProvider(
            @Value("${security.jwt.secret}") String jwtSecret,
            @Value("${security.jwt.expiration-ms:604800000}") long jwtExpirationMs
    ) {
        this.signingKey = Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8));
        this.jwtExpirationMs = jwtExpirationMs;
    }

    public Map<String, String> generateToken(CustomUserDetails userDetails) {
        Date now = new Date();
        Date expiryDate = new Date(now.getTime() + jwtExpirationMs);
        String tokenId = UUID.randomUUID().toString();

        String token = Jwts.builder()
                .subject(String.valueOf(userDetails.getAccount().getUserId()))
                .claim("userId", userDetails.getAccount().getUserId())
                .claim("tokenId", tokenId)
                .issuedAt(now)
                .expiration(expiryDate)
                .signWith(signingKey)
                .compact();

        Map<String, String> result = new HashMap<>();
        result.put("token", token);
        result.put("tokenId", tokenId);
        return result;
    }

    public String getUserIdFromJwt(String token) {
        return parseClaims(token).getSubject();
    }

    public String getTokenIdFromJwt(String token) {
        return parseClaims(token).get("tokenId", String.class);
    }

    /**
     * Validates the token's signature and expiry.
     * Throws the underlying JJWT exception (MalformedJwtException, ExpiredJwtException,
     * UnsupportedJwtException, IllegalArgumentException) on failure — callers should
     * catch these, e.g. in the JWT auth filter or a @ControllerAdvice.
     */
    public boolean validateToken(String authToken) {
        parseClaims(authToken);
        return true;
    }

    private Claims parseClaims(String token) {
        return Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}