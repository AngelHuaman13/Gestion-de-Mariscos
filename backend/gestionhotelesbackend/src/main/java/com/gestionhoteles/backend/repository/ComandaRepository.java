package com.gestionhoteles.backend.repository;

import com.gestionhoteles.backend.entity.Comanda;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.Optional;

public interface ComandaRepository extends JpaRepository<Comanda, Integer> {
    Optional<Comanda> findFirstByMesaIdMesaAndEstadoInOrderByFechaDesc(Integer idMesa, Collection<String> estados);
}
