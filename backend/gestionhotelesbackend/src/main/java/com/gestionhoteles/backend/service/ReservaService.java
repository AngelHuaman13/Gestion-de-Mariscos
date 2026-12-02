package com.gestionhoteles.backend.service;

import com.gestionhoteles.backend.entity.Reserva;
import com.gestionhoteles.backend.exception.BadRequestException;
import com.gestionhoteles.backend.exception.ResourceNotFoundException;
import com.gestionhoteles.backend.repository.ReservaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Solicitudes de "Reserva tu mesa" que revisa el administrador. */
@Service
@RequiredArgsConstructor
public class ReservaService {

    /** Estado con el que se guarda cada solicitud nueva (ver Reserva#antesDeGuardar). */
    public static final String PENDIENTE = "Pendiente de confirmación";
    public static final String CONFIRMADA = "Confirmada";
    public static final String CANCELADA = "Cancelada";

    /** Estados que el administrador puede elegir en la bandeja de entrada. */
    public static final List<String> ESTADOS = List.of(PENDIENTE, CONFIRMADA, CANCELADA);

    private static final Sort RECIENTES_PRIMERO = Sort.by(Sort.Direction.DESC, "fechaSolicitud", "idReserva");

    private final ReservaRepository repo;

    public List<Reserva> listar() {
        return repo.findAll(RECIENTES_PRIMERO);
    }

    public long contarPendientes() {
        return repo.countByEstado(PENDIENTE);
    }

    @Transactional
    public Reserva cambiarEstado(Integer id, String estado) {
        String nuevoEstado = estado == null ? "" : estado.trim();
        if (!ESTADOS.contains(nuevoEstado)) {
            throw new BadRequestException("Estado no válido. Usa: " + String.join(", ", ESTADOS) + ".");
        }
        Reserva reserva = repo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("No existe la reserva #" + id + "."));
        reserva.setEstado(nuevoEstado);
        return repo.save(reserva);
    }
}
