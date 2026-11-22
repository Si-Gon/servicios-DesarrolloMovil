package com.rinconsur.catalogos.excepcion;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.Map;

@RestControllerAdvice
public class ManejadorDeErrores {

    private static final Logger registro = LoggerFactory.getLogger(ManejadorDeErrores.class);

    @ExceptionHandler(ErrorDeNegocio.class)
    public ResponseEntity<Map<String, String>> deNegocio(ErrorDeNegocio e) {
        return ResponseEntity.status(e.getEstado()).body(Map.of("motivo", e.getMotivo()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> deValidacion(MethodArgumentNotValidException e) {
        String motivo = e.getBindingResult().getFieldErrors().stream()
            .findFirst()
            .map(err -> err.getDefaultMessage())
            .orElse("Los datos enviados no son válidos.");
        return ResponseEntity.badRequest().body(Map.of("motivo", motivo));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, String>> deCuerpoIlegible(HttpMessageNotReadableException e) {
        return ResponseEntity.badRequest()
            .body(Map.of("motivo", "El cuerpo de la petición no es válido."));
    }

    @ExceptionHandler({MethodArgumentTypeMismatchException.class, MissingServletRequestParameterException.class})
    public ResponseEntity<Map<String, String>> deParametro(Exception e) {
        return ResponseEntity.badRequest()
            .body(Map.of("motivo", "Alguno de los datos enviados no es válido."));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, String>> deBase(DataIntegrityViolationException e) {
        registro.warn("Choque con una restricción de la base: {}", e.getMostSpecificCause().getMessage());
        return ResponseEntity.status(HttpStatus.CONFLICT)
            .body(Map.of("motivo", "Ya existe un registro con ese código en los datos maestros."));
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<Map<String, String>> deRuta(NoResourceFoundException e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
            .body(Map.of("motivo", "La ruta solicitada no existe en este servicio."));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, String>> generico(Exception e) {
        registro.error("Error no controlado", e);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
            .body(Map.of("motivo", "Ocurrió un problema en el servicio de catálogos."));
    }
}
