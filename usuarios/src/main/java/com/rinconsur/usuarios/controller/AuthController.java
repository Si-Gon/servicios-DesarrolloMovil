package com.rinconsur.usuarios.controller;

import com.rinconsur.usuarios.dto.CambioClavePeticion;
import com.rinconsur.usuarios.dto.LoginPeticion;
import com.rinconsur.usuarios.dto.LoginRespuesta;
import com.rinconsur.usuarios.dto.UsuarioVista;
import com.rinconsur.usuarios.excepcion.ErrorDeNegocio;
import com.rinconsur.usuarios.model.PreguntaSeguridad;
import com.rinconsur.usuarios.model.Usuario;
import com.rinconsur.usuarios.repository.PreguntaSeguridadRepositorio;
import com.rinconsur.usuarios.seguridad.CuentasServicio;
import com.rinconsur.usuarios.seguridad.JwtServicio;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Autenticación", description = "Inicio de sesión y preguntas de seguridad")
public class AuthController {

    private final CuentasServicio cuentas;
    private final JwtServicio jwt;
    private final PreguntaSeguridadRepositorio preguntas;

    public AuthController(CuentasServicio cuentas, JwtServicio jwt, PreguntaSeguridadRepositorio preguntas) {
        this.cuentas = cuentas;
        this.jwt = jwt;
        this.preguntas = preguntas;
    }

    @PostMapping("/login")
    @Operation(summary = "Valida RUT y clave, y devuelve el token con el perfil dentro")
    public LoginRespuesta login(@Valid @RequestBody LoginPeticion peticion) {
        Usuario u = cuentas.autenticar(peticion.rut(), peticion.clave());

        return new LoginRespuesta(jwt.emitir(u), UsuarioVista.de(u));
    }

    @GetMapping("/preguntas")
    @Operation(summary = "Preguntas de seguridad activas para el primer acceso")
    public List<PreguntaSeguridad> preguntas() {
        return preguntas.findByActivaTrueOrderByIdAsc();
    }

    @PutMapping("/clave")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Cambia la clave de la cuenta del token")
    public void cambiarClave(
        @RequestHeader(value = "Authorization", required = false) String autorizacion,
        @Valid @RequestBody CambioClavePeticion peticion
    ) {
        String rut = rutDelToken(autorizacion)
            .orElseThrow(() -> ErrorDeNegocio.noAutorizado("Falta el token o no es válido."));
        cuentas.cambiarClave(rut, peticion.claveNueva());
    }

    private Optional<String> rutDelToken(String autorizacion) {
        if (autorizacion == null || !autorizacion.startsWith("Bearer ")) {
            return Optional.empty();
        }
        return jwt.rutDe(autorizacion.substring("Bearer ".length()).trim());
    }
}
