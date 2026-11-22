package com.rinconsur.catalogos;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@OpenAPIDefinition(info = @Info(
    title = "Rincón Sur - API de Catálogos",
    version = "1.0",
    description = "Accesos, bloques horarios, clasificaciones, rangos etarios y tipos de compañía"
))
public class CatalogosApplication {

    public static void main(String[] args) {
        SpringApplication.run(CatalogosApplication.class, args);
    }
}
