package com.gestionhoteles.backend.controller;

import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class AdminViewController {
    @GetMapping({"/admin", "/admin/dashboard"})
    public String dashboard(HttpSession session) {
        if (!Boolean.TRUE.equals(session.getAttribute("admin"))) {
            return "redirect:/login";
        }
        return "admin-dashboard";
    }

    @GetMapping("/admin/pedidos")
    public String pedidos(HttpSession session) {
        if (!Boolean.TRUE.equals(session.getAttribute("admin"))) {
            return "redirect:/login";
        }
        return "admin-pedidos";
    }

    @GetMapping("/admin-login.html")
    public String loginAntiguo() {
        return "redirect:/login";
    }
}
