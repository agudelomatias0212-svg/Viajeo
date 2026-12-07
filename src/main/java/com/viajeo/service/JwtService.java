package com.viajeo.service;

import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.viajeo.models.Usuario;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;

/** Crea y valida los tokens JWT del login. */
@Service
public class JwtService {

    /** Cuánto dura una sesión antes de pedir login otra vez. */
    private static final long HORAS_DE_SESION = 8;

    private final Key llave;
    private final Duration duracion;
    private final Clock reloj;

    public JwtService(@Value("${JWT_SECRET}") String secreto, Clock reloj) {
        if (secreto == null || secreto.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("JWT_SECRET debe tener al menos 32 caracteres (revisa el archivo .env)");
        }
        this.llave = Keys.hmacShaKeyFor(secreto.getBytes(StandardCharsets.UTF_8));
        this.duracion = Duration.ofHours(HORAS_DE_SESION);
        this.reloj = reloj;
    }

    public record Token(String valor, Instant vence) {
    }

    /** Token firmado con el id y el rol del usuario. */
    public Token crear(Usuario usuario) {
        Instant ahora = reloj.instant();
        Instant vence = ahora.plus(duracion);
        String valor = Jwts.builder()
                .setSubject(String.valueOf(usuario.getId()))
                .claim("rol", usuario.getRol().name())
                .setIssuedAt(Date.from(ahora))
                .setExpiration(Date.from(vence))
                .signWith(llave, SignatureAlgorithm.HS256)
                .compact();
        return new Token(valor, vence);
    }

    /** Devuelve el id del usuario si el token es válido; si no, lanza 401. */
    public Long validar(String token) {
        try {
            Claims claims = Jwts.parserBuilder().setSigningKey(llave).build()
                    .parseClaimsJws(token).getBody();
            return Long.valueOf(claims.getSubject());
        } catch (ExpiredJwtException e) {
            throw ApiException.noAutenticado("TOKEN_VENCIDO", "La sesión venció; inicia sesión de nuevo");
        } catch (JwtException | IllegalArgumentException e) {
            throw ApiException.noAutenticado("TOKEN_INVALIDO", "El token no es válido");
        }
    }
}
