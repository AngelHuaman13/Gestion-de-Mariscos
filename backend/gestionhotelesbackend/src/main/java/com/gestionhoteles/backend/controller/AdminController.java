package com.gestionhoteles.backend.controller;

import com.gestionhoteles.backend.dto.SalonDtos.ComandaDto;
import com.gestionhoteles.backend.dto.ResumenAdminDto;
import com.gestionhoteles.backend.service.DashboardService;
import com.gestionhoteles.backend.service.SalonService;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
public class AdminController {
    private final SalonService salonService;
    private final DashboardService dashboardService;

    public AdminController(SalonService salonService, DashboardService dashboardService) {
        this.salonService = salonService;
        this.dashboardService = dashboardService;
    }

    /** Indicadores generales para el dashboard administrativo. */
    @GetMapping("/resumen")
    public ResumenAdminDto resumen(HttpSession session) {
        exigirAdmin(session);
        return dashboardService.resumen();
    }

    @GetMapping("/comandas")
    public List<ComandaDto> comandas(HttpSession session) {
        exigirAdmin(session);
        return salonService.listarComandasActivas();
    }

    private void exigirAdmin(HttpSession session) {
        if (!Boolean.TRUE.equals(session.getAttribute("admin"))) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                    "Debes iniciar sesión como administrador.");
        }
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpSession session) {
        session.invalidate();
        return ResponseEntity.noContent().build();
    }

}
