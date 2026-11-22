package com.rinconsur.gateway.seguridad;

import org.springframework.stereotype.Component;

@Component
public class PoliticaDeAcceso {

    private static final String ADMINISTRADOR = "P-05";

    public boolean esPublica(String metodo, String ruta) {
        return "OPTIONS".equals(metodo)
            || ruta.startsWith("/api/auth/")
            || ruta.startsWith("/v3/api-docs")
            || ruta.startsWith("/swagger-ui")
            || ruta.startsWith("/docs/")
            || ruta.startsWith("/actuator/");
    }

    public boolean esSoloAdministrador(String metodo, String ruta) {
        if (ruta.equals("/api/usuarios")) {
            return true;
        }
        if (ruta.startsWith("/api/usuarios/") && !"GET".equals(metodo)) {
            return true;
        }
        return "POST".equals(metodo) && ruta.equals("/api/usuarios");
    }

    public boolean esAdministrador(String rol) {
        return ADMINISTRADOR.equals(rol);
    }
}
