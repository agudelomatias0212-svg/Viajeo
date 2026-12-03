package com.viajeo;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import io.github.cdimascio.dotenv.Dotenv;

@SpringBootApplication
public class ViajeoApplication {

    public static void main(String[] args) {
        // Carga el archivo .env (si existe) como propiedades del sistema,
        // igual que el ejemplo del instructor.
        Dotenv dotenv = Dotenv.configure().ignoreIfMissing().load();
        dotenv.entries().forEach(e -> System.setProperty(e.getKey(), e.getValue()));
        SpringApplication.run(ViajeoApplication.class, args);
    }
}
