package com.viajeo;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ApplicationContext;

import com.viajeo.service.DatosInicialesService;

import io.github.cdimascio.dotenv.Dotenv;

@SpringBootApplication
public class ViajeoApplication {

	public static void main(String[] args) {
		// Carga el archivo .env como propiedades del sistema (igual que el ejemplo del instructor).
		Dotenv dotenv = Dotenv.load();
		dotenv.entries().forEach(entry -> System.setProperty(entry.getKey(), entry.getValue()));
		ApplicationContext contexto = SpringApplication.run(ViajeoApplication.class, args);
		// Con la aplicación ya arrancada, se llenan las tablas de apoyo si están vacías.
		contexto.getBean(DatosInicialesService.class).cargar();
	}

}
