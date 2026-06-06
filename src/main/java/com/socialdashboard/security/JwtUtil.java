package com.socialdashboard.security;

import io.jsonwebtoken.*;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

import java.security.Key;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

/**
 * UTILITY: JwtUtil
 *
 * Gestisce tutto il ciclo di vita dei JWT:
 * - Generazione del token (access token e refresh token)
 * - Estrazione dei dati dal token (subject, expiration, ecc.)
 * - Validazione del token
 *
 * Un JWT è composto da tre parti separate da ".":
 * HEADER.PAYLOAD.SIGNATURE
 *
 * Esempio payload:
 * {
 *   "sub": "user@email.com",     ← subject (email utente)
 *   "iat": 1699000000,           ← issued at (timestamp creazione)
 *   "exp": 1699086400,           ← expiration (timestamp scadenza)
 *   "role": "USER"               ← claim custom
 * }
 */
@Component
@Slf4j
public class JwtUtil {

    // Chiave segreta letta da application.properties
    @Value("${jwt.secret}")
    private String secretKey;

    // Durata access token in ms (24h)
    @Value("${jwt.expiration}")
    private long jwtExpiration;

    // Durata refresh token in ms (7gg)
    @Value("${jwt.refresh-expiration}")
    private long refreshExpiration;

    // ===================== GENERAZIONE TOKEN =====================

    /**
     * Genera un access token JWT per l'utente.
     * Include claims extra (es. ruolo).
     */
    public String generateToken(UserDetails userDetails) {
        Map<String, Object> extraClaims = new HashMap<>();
        // Aggiunge il ruolo come claim custom nel token
        extraClaims.put("role", userDetails.getAuthorities().stream()
            .findFirst()
            .map(a -> a.getAuthority().replace("ROLE_", ""))
            .orElse("USER"));
        return buildToken(extraClaims, userDetails, jwtExpiration);
    }

    /**
     * Genera un refresh token (più duraturo, meno informazioni).
     * Usato per ottenere un nuovo access token senza ri-autenticarsi.
     */
    public String generateRefreshToken(UserDetails userDetails) {
        return buildToken(new HashMap<>(), userDetails, refreshExpiration);
    }

    /**
     * Costruisce il token JWT con JJWT library.
     */
    private String buildToken(Map<String, Object> extraClaims, UserDetails userDetails, long expiration) {
        return Jwts.builder()
            .setClaims(extraClaims)
            .setSubject(userDetails.getUsername())          // email come subject
            .setIssuedAt(new Date(System.currentTimeMillis()))
            .setExpiration(new Date(System.currentTimeMillis() + expiration))
            .signWith(getSigningKey(), SignatureAlgorithm.HS256)  // firma HMAC-SHA256
            .compact();
    }

    // ===================== ESTRAZIONE CLAIMS =====================

    /**
     * Estrae l'email (subject) dal token.
     */
    public String extractUsername(String token) {
        return extractClaim(token, Claims::getSubject);
    }

    /**
     * Estrae la data di scadenza dal token.
     */
    public Date extractExpiration(String token) {
        return extractClaim(token, Claims::getExpiration);
    }

    /**
     * Metodo generico per estrarre qualsiasi claim.
     * Usa una Function<Claims, T> come resolver.
     */
    public <T> T extractClaim(String token, Function<Claims, T> claimsResolver) {
        final Claims claims = extractAllClaims(token);
        return claimsResolver.apply(claims);
    }

    /**
     * Parsa il token e restituisce tutti i claims.
     * Lancia eccezione se il token è invalido o scaduto.
     */
    private Claims extractAllClaims(String token) {
        return Jwts.parserBuilder()
            .setSigningKey(getSigningKey())
            .build()
            .parseClaimsJws(token)
            .getBody();
    }

    // ===================== VALIDAZIONE =====================

    /**
     * Valida il token:
     * 1. L'username nel token corrisponde all'utente?
     * 2. Il token non è scaduto?
     */
    public boolean isTokenValid(String token, UserDetails userDetails) {
        try {
            final String username = extractUsername(token);
            return username.equals(userDetails.getUsername()) && !isTokenExpired(token);
        } catch (JwtException | IllegalArgumentException e) {
            log.warn("JWT validation failed: {}", e.getMessage());
            return false;
        }
    }

    public boolean isTokenExpired(String token) {
        return extractExpiration(token).before(new Date());
    }

    // ===================== CHIAVE DI FIRMA =====================

    /**
     * Decodifica la chiave segreta Base64 e crea un oggetto Key.
     * La chiave deve essere almeno 256 bit per HS256.
     */
    private Key getSigningKey() {
        byte[] keyBytes = Decoders.BASE64.decode(secretKey);
        return Keys.hmacShaKeyFor(keyBytes);
    }
}
