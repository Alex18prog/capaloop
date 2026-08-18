package com.capaloop.security;

import com.capaloop.domain.Role;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jws;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;

/**
 * Emite y valida los JWT que usa la API stateless (ver SecurityConfig /
 * JwtAuthenticationFilter). El rol va embebido como claim "role": asi el
 * filtro de cada peticion no necesita volver a consultar el
 * UserDetailsService -ni la base de datos- solo para saber el rol, le
 * basta con verificar la firma del token.
 */
@Service
public class JwtService {

    private static final String ROLE_CLAIM = "role";

    private final SecretKey key;
    private final long expirationMinutes;

    public JwtService(@Value("${capaloop.jwt.secret}") String secret,
                       @Value("${capaloop.jwt.expiration-minutes}") long expirationMinutes) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expirationMinutes = expirationMinutes;
    }

    public long getExpirationMinutes() {
        return expirationMinutes;
    }

    public String generateToken(String username, Role role) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(username)
                .claim(ROLE_CLAIM, role.name())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(expirationMinutes * 60)))
                .signWith(key)
                .compact();
    }

    /** @throws JwtException si el token no es valido: firma incorrecta, formato invalido o expirado. */
    public ParsedToken parse(String token) {
        Jws<Claims> jws = Jwts.parser().verifyWith(key).build().parseSignedClaims(token);
        String username = jws.getPayload().getSubject();
        Role role = Role.valueOf(jws.getPayload().get(ROLE_CLAIM, String.class));
        return new ParsedToken(username, role);
    }

    public record ParsedToken(String username, Role role) {
    }
}
