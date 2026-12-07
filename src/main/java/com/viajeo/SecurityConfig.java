package com.viajeo;

import java.time.Clock;

import org.springframework.boot.autoconfigure.orm.jpa.HibernatePropertiesCustomizer;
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

    /** Las fechas con hora se guardan en UTC (se configura aquí para no tocar application.properties). */
    @Bean
    public HibernatePropertiesCustomizer horasEnUtc() {
        return propiedades -> propiedades.put("hibernate.jdbc.time_zone", "UTC");
    }
}
