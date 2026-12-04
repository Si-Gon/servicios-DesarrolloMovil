package com.rinconsur.medicion.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "evento_dia")
public class EventoDia {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_evento")
    private Integer id;

    @Column(nullable = false, length = 6)
    private String codigo;

    @Column(name = "fecha_inicio", nullable = false)
    private LocalDate fechaInicio;

    @Column(name = "fecha_fin", nullable = false)
    private LocalDate fechaFin;

    @Column(name = "id_tipo_evento", nullable = false)
    private Integer idTipoEvento;

    @Column(name = "id_acceso")
    private Integer idAcceso;

    @Column(nullable = false, length = 200)
    private String descripcion;

    @Column(name = "id_usuario_registra", nullable = false)
    private Integer idUsuarioRegistra;

    @Column(name = "fecha_registro", insertable = false, updatable = false)
    private LocalDateTime fechaRegistro;

    @Column(name = "anulado", nullable = false)
    private Boolean anulado = Boolean.FALSE;

    @Column(name = "motivo_anulacion", length = 200)
    private String motivoAnulacion;

    @Column(name = "id_usuario_anula")
    private Integer idUsuarioAnula;

    @Column(name = "fecha_anulacion")
    private LocalDateTime fechaAnulacion;
}
