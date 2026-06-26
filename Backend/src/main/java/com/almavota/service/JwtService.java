package com.almavota.service;

import com.almavota.enums.TipoRol;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

import java.util.Date;

@Service
public class JwtService {
    private final String SECRET =
            "almavotaalmavotaalmavotaalmavotaalmavota";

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
                .signWith(
                        Keys.hmacShaKeyFor(
                                SECRET.getBytes()
                        )
                )
                .compact();
    }
}
