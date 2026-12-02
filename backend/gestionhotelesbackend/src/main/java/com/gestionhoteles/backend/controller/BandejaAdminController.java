package com.gestionhoteles.backend.controller;

import com.gestionhoteles.backend.dto.BandejaDtos.EstadoReservaRequest;
import com.gestionhoteles.backend.dto.BandejaDtos.MarcarLeidoRequest;
import com.gestionhoteles.backend.dto.BandejaDtos.ResumenBandeja;
import com.gestionhoteles.backend.exception.BadRequestException;
import com.gestionhoteles.backend.service.MensajeContactoService;
import com.gestionhoteles.backend.service.ReservaService;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Bandeja de entrada del administrador: mensajes del formulario de Contacto
 * y solicitudes de "Reserva tu mesa". Solo responde con sesión de administrador.
 */
@RestController
@RequestMapping("/api/admin/bandeja")
@RequiredArgsConstructor
public class BandejaAdminController {

    private final MensajeContactoService mensajes;
    private final ReservaService reservas;

    @GetMapping("/resumen")
    public ResponseEntity<?> resumen(HttpSession session) {
        if (!esAdmin(session)) {
            return noAutorizado();
        }
        return ResponseEntity.ok(new ResumenBandeja(mensajes.contarNoLeidos(), reservas.contarPendientes()));
    }

    @GetMapping("/mensajes")
    public ResponseEntity<?> listarMensajes(HttpSession session) {
        if (!esAdmin(session)) {
            return noAutorizado();
        }
        return ResponseEntity.ok(mensajes.listar());
    }

    @PatchMapping("/mensajes/{id}")
    public ResponseEntity<?> marcarMensaje(@PathVariable Integer id,
                                           @RequestBody(required = false) MarcarLeidoRequest body,
                                           HttpSession session) {
        if (!esAdmin(session)) {
            return noAutorizado();
        }
        if (body == null || body.leido() == null) {
            throw new BadRequestException("Indica si el mensaje está leído (leido: true o false).");
        }
        return ResponseEntity.ok(mensajes.marcarLeido(id, body.leido()));
    }

    @DeleteMapping("/mensajes/{id}")
    public ResponseEntity<?> eliminarMensaje(@PathVariable Integer id, HttpSession session) {
        if (!esAdmin(session)) {
            return noAutorizado();
        }
        mensajes.eliminar(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/reservas")
    public ResponseEntity<?> listarReservas(HttpSession session) {
        if (!esAdmin(session)) {
            return noAutorizado();
        }
        return ResponseEntity.ok(reservas.listar());
    }

    @PatchMapping("/reservas/{id}")
    public ResponseEntity<?> cambiarEstadoReserva(@PathVariable Integer id,
                                                  @RequestBody(required = false) EstadoReservaRequest body,
                                                  HttpSession session) {
        if (!esAdmin(session)) {
            return noAutorizado();
        }
        return ResponseEntity.ok(reservas.cambiarEstado(id, body == null ? null : body.estado()));
    }

    private boolean esAdmin(HttpSession session) {
        return Boolean.TRUE.equals(session.getAttribute("admin"));
    }

    private ResponseEntity<Map<String, Object>> noAutorizado() {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(Map.of("codigo", 401, "mensaje", "Debes iniciar sesión como administrador."));
    }
}
