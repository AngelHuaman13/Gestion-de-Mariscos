package com.gestionhoteles.backend.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class SalonViewController {

    @GetMapping("/mesas")
    public String mesas() {
        return "mesas";
    }
}
