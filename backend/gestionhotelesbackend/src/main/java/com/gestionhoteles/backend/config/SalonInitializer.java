package com.gestionhoteles.backend.config;

import com.gestionhoteles.backend.entity.Mesa;
import com.gestionhoteles.backend.entity.Plato;
import com.gestionhoteles.backend.repository.MesaRepository;
import com.gestionhoteles.backend.repository.PlatoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;

import java.math.BigDecimal;

/** Carga 12 mesas y la carta de ejemplo la primera vez que arranca la base. */
@Configuration
@RequiredArgsConstructor
public class SalonInitializer {

    private static final int TOTAL_MESAS = 12;

    private final MesaRepository mesas;
    private final PlatoRepository platos;

    @Bean
    CommandLineRunner cargarSalon() {
        return args -> {
            if (mesas.count() == 0) {
                for (int n = 1; n <= TOTAL_MESAS; n++) {
                    Mesa mesa = new Mesa();
                    mesa.setNumero(n);
                    mesa.setEstado("LIBRE");
                    mesas.save(mesa);
                }
            }

            if (platos.count() == 0) {
                // Entradas
                plato("Tiradito de Pescado", "Láminas de pescado fresco en crema de ají amarillo.", "Entradas", "32.00", "tiradito.jpg");
                plato("Leche de Tigre", "El jugo del ceviche con trozos de pescado y cancha.", "Entradas", "22.00", "leche-de-tigre.jpg");
                plato("Choritos a la Chalaca", "Choros frescos con salsa criolla y limón.", "Entradas", "28.00", "choritos.jpg");
                plato("Ceviche Mixto", "Pescado y mariscos frescos del día.", "Entradas", "38.00", "ceviche.png");
                // Platos de fondo
                plato("Arroz con Mariscos", "Arroz meloso con mariscos y ají panca.", "Platos de fondo", "45.00", "arroz-con-mariscos.jpg");
                plato("Jalea Mixta", "Fritura crocante de pescado y mariscos con yuca.", "Platos de fondo", "52.00", "jalea.jpg");
                plato("Chaufa de Mariscos", "Arroz chaufa salteado al wok con mariscos.", "Platos de fondo", "38.00", "chaufa-mariscos.jpg");
                plato("Pescado Frito", "Pescado entero frito con arroz y ensalada.", "Platos de fondo", "40.00", "pescado-frito.jpg");
                plato("Pulpo al Olivo", "Pulpo tierno en crema de aceituna.", "Platos de fondo", "42.00", "pulpo.png");
                plato("Langosta Entera", "Langosta del Mar de Grau a la parrilla.", "Platos de fondo", "120.00", "langosta.png");
                // Sopas
                plato("Parihuela", "Sopa marina concentrada con mariscos.", "Sopas", "48.00", "parihuela.jpg");
                plato("Chupe de Camarones", "Clásico chupe arequipeño con camarones.", "Sopas", "42.00", "chupe-camarones.jpg");
                // Bebidas
                plato("Chicha Morada", "Jarra de chicha morada helada.", "Bebidas", "18.00", "chicha-morada.jpg");
                plato("Limonada", "Limonada fresca, vaso grande.", "Bebidas", "9.00", "limonada.jpg");
                plato("Cerveza", "Cerveza bien helada.", "Bebidas", "12.00", "cerveza.jpg");
                // Postres
                plato("Suspiro Limeño", "Manjar blanco con merengue al oporto.", "Postres", "14.00", "suspiro-limeno.jpg");
                plato("Helado", "Dos bolas del sabor del día.", "Postres", "12.00", "helado.jpg");
            }
        };
    }

    private void plato(String nombre, String descripcion, String categoria, String precio, String imagen) {
        Plato p = new Plato();
        p.setNombre(nombre);
        p.setDescripcion(descripcion);
        p.setCategoria(categoria);
        p.setPrecio(new BigDecimal(precio));
        // Si la foto todavia no existe, usa el placeholder para no mostrar una imagen rota.
        p.setImagen(resolverImagen(imagen));
        p.setActivo(true);
        platos.save(p);
    }
        /** Busca la foto con cualquier extension comun; si no existe, usa el placeholder. */
    private String resolverImagen(String archivo) {
        String base = archivo.contains(".") ? archivo.substring(0, archivo.lastIndexOf('.')) : archivo;
        for (String ext : new String[]{"jpg", "jpeg", "png", "webp", "avif"}) {
            String candidato = base + "." + ext;
            if (new ClassPathResource("static/img/" + candidato).exists()) {
                return candidato;
            }
        }
        return "placeholder.svg";
    }
}
