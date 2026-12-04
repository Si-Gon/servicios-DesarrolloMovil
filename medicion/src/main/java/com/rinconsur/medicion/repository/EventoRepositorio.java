package com.rinconsur.medicion.repository;

import com.rinconsur.medicion.model.EventoDia;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface EventoRepositorio extends JpaRepository<EventoDia, Integer> {

    Optional<EventoDia> findByCodigo(String codigo);

    List<EventoDia> findByFechaInicioLessThanEqualAndFechaFinGreaterThanEqualOrderByIdAsc(
        LocalDate desde, LocalDate hasta);
}
