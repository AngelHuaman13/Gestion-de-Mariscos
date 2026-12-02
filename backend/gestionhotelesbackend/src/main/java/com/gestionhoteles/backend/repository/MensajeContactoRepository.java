package com.gestionhoteles.backend.repository;

import com.gestionhoteles.backend.entity.MensajeContacto;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MensajeContactoRepository extends JpaRepository<MensajeContacto, Integer> {

    /** Mensajes que el administrador todavía no revisa. */
    long countByLeidoFalse();
}
