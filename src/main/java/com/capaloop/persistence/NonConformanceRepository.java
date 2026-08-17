package com.capaloop.persistence;

import com.capaloop.domain.NonConformance;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NonConformanceRepository extends JpaRepository<NonConformance, String> {
}
