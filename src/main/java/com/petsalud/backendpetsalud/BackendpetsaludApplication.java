package com.petsalud.backendpetsalud;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Punto de arranque del backend de Clínica PetSalud.
 * <p>
 * Una sola aplicación Spring Boot reúne los dominios del caso (usuarios, mascotas, citas, expedientes, catálogo
 * y ventas, recompensas y notificaciones). Cada dominio se documenta como un microservicio lógico en su propio
 * grupo de OpenAPI ({@code OpenApiConfig}).
 */
@SpringBootApplication
public class BackendpetsaludApplication {

	/**
	 * Inicia la aplicación con {@code application.properties} y las variables de entorno.
	 *
	 * @param args argumentos de la línea de comandos, que se pasan a Spring Boot
	 */
	public static void main(String[] args) {
		SpringApplication.run(BackendpetsaludApplication.class, args);
	}

}
