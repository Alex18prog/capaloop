package com.capaloop.persistence;

import com.capaloop.domain.Capa;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CapaRepository extends JpaRepository<Capa, String> {

    /** Todas las CAPA vinculadas a una NonConformance dada (relacion N:M). */
    List<Capa> findByNonConformances_Id(String nonConformanceId);
}
