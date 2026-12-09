package com.almavota.service;

import com.almavota.enums.TipoRol;
import jakarta.annotation.PostConstruct;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

@Service
public class JwtService {
    @Value("${almavota.jwt.secret}")
    private String secreto;

    @PostConstruct
    void validarConfiguracion() {
        obtenerClave();
    }

    public String generarToken(
            String email,
            TipoRol rol) {

        return Jwts.builder()
                .subject(email)
                .claim("rol", rol.name())
                .issuedAt(new Date())
                .expiration(
                        new Date(
                                System.currentTimeMillis()
                                        + 86400000
                        )
                )
                .signWith(obtenerClave())
                .compact();
    }

    public Claims validarToken(String token) {
        return Jwts.parser()
                .verifyWith(obtenerClave())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    private SecretKey obtenerClave() {
        byte[] bytes = secreto.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32) {
            throw new IllegalStateException(
                    "ALMAVOTA_JWT_SECRET debe contener al menos 32 bytes."
            );
        }
        return Keys.hmacShaKeyFor(bytes);
    }
}
