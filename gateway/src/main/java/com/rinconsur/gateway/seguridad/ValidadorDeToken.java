package com.rinconsur.gateway.seguridad;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.util.Base64;
import java.util.Optional;

@Component
public class ValidadorDeToken {

    private final SecretKey clave;

    public ValidadorDeToken(@Value("${rinconsur.seguridad.clave}") String claveBase64) {
        this.clave = Keys.hmacShaKeyFor(Base64.getDecoder().decode(claveBase64));
    }

    public Optional<Claims> validar(String token) {
        try {
            return Optional.of(Jwts.parser().verifyWith(clave).build()
                .parseSignedClaims(token).getPayload());
        } catch (Exception e) {
            return Optional.empty();
        }
    }
}
