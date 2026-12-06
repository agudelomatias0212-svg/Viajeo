package com.viajeo.config;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/** Beans base: cifrador bcrypt y reloj. Solo se usa spring-security-crypto, sin Spring Security completo. */
@Configuration
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /** Reloj del sistema: los services lo usan para saber "ahora". */
    @Bean
    public Clock reloj() {
        return Clock.systemUTC();
    }
}
