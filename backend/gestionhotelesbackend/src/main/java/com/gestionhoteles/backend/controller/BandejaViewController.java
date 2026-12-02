package com.gestionhoteles.backend.controller;

import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/** Página de la bandeja de entrada (mensajes de contacto y reservas de mesa). */
@Controller
public class BandejaViewController {

    @GetMapping("/admin/bandeja")
    public String bandeja(HttpSession session) {
        if (!Boolean.TRUE.equals(session.getAttribute("admin"))) {
            return "redirect:/login";
        }
        return "admin-bandeja";
    }
}
