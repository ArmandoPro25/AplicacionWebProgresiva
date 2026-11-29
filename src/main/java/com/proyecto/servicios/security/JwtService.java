package com.proyecto.servicios.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.UUID;

@Component
public class JwtService {

    public static final String TIPO_ACCESO = "ACCESO";
    public static final String TIPO_PRE_2FA = "PRE_2FA";

    private static final String CLAIM_TIPO = "tipo";
    private static final long EXPIRACION_PRE_2FA_MS = 5 * 60 * 1000L;

    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.expiration-ms}")
    private long expirationMs;

    private SecretKey getKey() {
        return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    public long getExpirationMs() {
        return expirationMs;
    }

    /** Token temporal: solo sirve para completar el segundo factor, nunca para acceder a la API. */
    public String generarTokenTemporal(String correo) {
        return Jwts.builder()
                .setSubject(correo)
                .setId(UUID.randomUUID().toString())
                .claim(CLAIM_TIPO, TIPO_PRE_2FA)
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + EXPIRACION_PRE_2FA_MS))
                .signWith(getKey(), SignatureAlgorithm.HS256)
                .compact();
    }

    /** Token de acceso: su jti identifica la sesión registrada en base de datos. */
    public String generarTokenAcceso(String correo, String jti, Date expiracion) {
        return Jwts.builder()
                .setSubject(correo)
                .setId(jti)
                .claim(CLAIM_TIPO, TIPO_ACCESO)
                .setIssuedAt(new Date())
                .setExpiration(expiracion)
                .signWith(getKey(), SignatureAlgorithm.HS256)
                .compact();
    }

    public String extraerCorreo(String token) {
        return parseClaims(token).getSubject();
    }

    public String extraerJti(String token) {
        return parseClaims(token).getId();
    }

    public String extraerTipo(String token) {
        return parseClaims(token).get(CLAIM_TIPO, String.class);
    }

    public boolean esTokenValido(String token, UserDetails userDetails) {
        String correo = extraerCorreo(token);
        return correo.equals(userDetails.getUsername()) && !tokenExpirado(token);
    }

    private boolean tokenExpirado(String token) {
        return parseClaims(token).getExpiration().before(new Date());
    }

    private Claims parseClaims(String token) {
        return Jwts.parserBuilder().setSigningKey(getKey()).build()
                .parseClaimsJws(token).getBody();
    }
}