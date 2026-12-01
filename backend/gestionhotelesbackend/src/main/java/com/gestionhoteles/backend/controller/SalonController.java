package com.gestionhoteles.backend.controller;

import com.gestionhoteles.backend.dto.SalonDtos.ComandaDto;
import com.gestionhoteles.backend.dto.SalonDtos.EstadoMesaRequest;
import com.gestionhoteles.backend.dto.SalonDtos.GuardarComandaRequest;
import com.gestionhoteles.backend.entity.Plato;
import com.gestionhoteles.backend.service.SalonService;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/salon")
@RequiredArgsConstructor
public class SalonController {

    private final SalonService service;

    /** En application.properties: app.salon.requiere-admin=true para exigir sesion de admin. */
    @Value("${app.salon.requiere-admin:false}")
    private boolean requiereAdmin;

    private boolean bloqueado(HttpSession session) {
        return requiereAdmin && !Boolean.TRUE.equals(session.getAttribute("admin"));
    }

    private ResponseEntity<Map<String, Object>> noAutorizado() {
        return ResponseEntity.status(401)
                .body(Map.of("codigo", 401, "mensaje", "Debes iniciar sesión como administrador."));
    }

    /** La carta es publica. */
    @GetMapping("/platos")
    public List<Plato> platos() {
        return service.listarPlatos();
    }

    @GetMapping("/mesas")
    public ResponseEntity<?> mesas(HttpSession session) {
        if (bloqueado(session)) {
            return noAutorizado();
        }
        return ResponseEntity.ok(service.listarMesas());
    }

    @PutMapping("/mesas/{id}/estado")
    public ResponseEntity<?> cambiarEstado(@PathVariable Integer id,
                                           @RequestBody EstadoMesaRequest req,
                                           HttpSession session) {
        if (bloqueado(session)) {
            return noAutorizado();
        }
        return ResponseEntity.ok(service.cambiarEstado(id, req.estado()));
    }

    @GetMapping("/mesas/{id}/comanda")
    public ResponseEntity<?> comanda(@PathVariable Integer id, HttpSession session) {
        if (bloqueado(session)) {
            return noAutorizado();
        }
        Optional<ComandaDto> comanda = service.obtenerComanda(id);
        if (comanda.isEmpty()) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.ok(comanda.get());
    }

    @PutMapping("/mesas/{id}/comanda")
    public ResponseEntity<?> guardarComanda(@PathVariable Integer id,
                                            @RequestBody GuardarComandaRequest req,
                                            HttpSession session) {
        if (bloqueado(session)) {
            return noAutorizado();
        }
        return ResponseEntity.ok(service.guardarComanda(id, req));
    }
}
