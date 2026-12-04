package com.rinconsur.usuarios.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import lombok.Data;

import java.io.Serializable;

@Data
@Entity
@Table(name = "respuesta_seguridad")
@IdClass(RespuestaSeguridad.Clave.class)
public class RespuestaSeguridad {

    @Id
    @Column(name = "id_usuario")
    private Integer idUsuario;

    @Id
    @Column(name = "id_pregunta")
    private Integer idPregunta;

    @Column(name = "respuesta_hash", nullable = false)
    private String respuestaHash;

    @Data
    public static class Clave implements Serializable {
        private Integer idUsuario;
        private Integer idPregunta;
    }
}
