package com.gestionhoteles.backend.repository;

import com.gestionhoteles.backend.entity.Plato;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PlatoRepository extends JpaRepository<Plato, Integer> {
    List<Plato> findByActivoTrueOrderByCategoriaAscNombreAsc();
}
