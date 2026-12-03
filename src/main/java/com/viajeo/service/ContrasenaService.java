package com.viajeo.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/**
 * Cifrado de contraseñas: primero SHA-256 (en Base64) y luego bcrypt.
 * El pre-hash evita el límite de 72 bytes de bcrypt (guía de hashing del instructor).
 */
@Service
public class ContrasenaService {

    public static final int LONGITUD_MINIMA = 8;

    private final PasswordEncoder passwordEncoder;

    public ContrasenaService(PasswordEncoder passwordEncoder) {
        this.passwordEncoder = passwordEncoder;
    }

    /** Devuelve el hash que se guarda en la base de datos. */
    public String cifrar(String contrasenaPlana) {
        return passwordEncoder.encode(preHash(contrasenaPlana));
    }

    /** Compara una contraseña escrita por el usuario con el hash guardado. */
    public boolean coincide(String contrasenaPlana, String hashGuardado) {
        return passwordEncoder.matches(preHash(contrasenaPlana), hashGuardado);
    }

    private String preHash(String contrasenaPlana) {
        try {
            MessageDigest sha256 = MessageDigest.getInstance("SHA-256");
            byte[] resumen = sha256.digest(contrasenaPlana.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(resumen);
        } catch (NoSuchAlgorithmException e) {
            // Toda JVM trae SHA-256; si no, es un error de instalación.
            throw new IllegalStateException("SHA-256 no disponible", e);
        }
    }
}
