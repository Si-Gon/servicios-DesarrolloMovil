package com.rinconsur.usuarios.excepcion;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpMethod;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.mock.http.MockHttpInputMessage;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Errores uniformes del servicio de usuarios")
class ManejadorDeErroresTest {

    private final ManejadorDeErrores manejador = new ManejadorDeErrores();

    @Test
    void deNegocio_respetaElCodigoYElMotivo() {
        var respuesta = manejador.deNegocio(ErrorDeNegocio.noEncontrado("No existe la cuenta 99."));

        assertThat(respuesta.getStatusCode().value()).isEqualTo(404);
        assertThat(respuesta.getBody()).containsEntry("motivo", "No existe la cuenta 99.");
    }

    @Test
    void deCuerpoIlegible_responde400ConUnTextoFijo() {
        var respuesta = manejador.deCuerpoIlegible(
            new HttpMessageNotReadableException("ilegible", new MockHttpInputMessage(new byte[0])));

        assertThat(respuesta.getStatusCode().value()).isEqualTo(400);
        assertThat(respuesta.getBody())
            .isEqualTo(Map.of("motivo", "El cuerpo de la petición no es válido."));
    }

    @Test
    void deParametro_responde400CuandoFaltaUnDato() {
        var respuesta = manejador.deParametro(new MissingServletRequestParameterException("fecha", "String"));

        assertThat(respuesta.getStatusCode().value()).isEqualTo(400);
        assertThat(respuesta.getBody()).containsEntry("motivo", "Alguno de los datos enviados no es válido.");
    }

    @Test
    void deBase_responde409CuandoChocaUnaRestriccion() {
        var respuesta = manejador.deBase(new DataIntegrityViolationException("duplicado"));

        assertThat(respuesta.getStatusCode().value()).isEqualTo(409);
        assertThat(respuesta.getBody())
            .containsEntry("motivo", "Ese RUT o ese correo ya está registrado en otra cuenta.");
    }

    @Test
    void deRuta_responde404CuandoLaRutaNoExiste() {
        var respuesta = manejador.deRuta(new NoResourceFoundException(HttpMethod.GET, "/api/nada", null));

        assertThat(respuesta.getStatusCode().value()).isEqualTo(404);
        assertThat(respuesta.getBody())
            .containsEntry("motivo", "La ruta solicitada no existe en este servicio.");
    }

    @Test
    void generico_responde500SinContarElDetalle() {
        var respuesta = manejador.generico(new RuntimeException("boom"));

        assertThat(respuesta.getStatusCode().value()).isEqualTo(500);
        assertThat(respuesta.getBody())
            .containsEntry("motivo", "Ocurrió un problema en el servicio de usuarios.");
    }
}
