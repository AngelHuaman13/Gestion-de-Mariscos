package com.gestionhoteles.backend.config;

import com.gestionhoteles.backend.entity.Producto;
import com.gestionhoteles.backend.entity.Usuario;
import com.gestionhoteles.backend.repository.ProductoRepository;
import com.gestionhoteles.backend.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Configuration
@RequiredArgsConstructor
public class DataInitializer {
    private final ProductoRepository productos;
    private final UsuarioRepository usuarios;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.admin.usuario:admin@mail.com}")
    private String correoAdmin;

    @Value("${app.admin.password:admin123}")
    private String passwordAdmin;

    @Bean
    CommandLineRunner cargarProductos() {
        return args -> {
            cargarAdministrador();
            cargarUsuarioDemo();
            if (productos.count() == 0) {
                productos.save(crearProducto("Langosta Entera", "Langosta del Mar de Grau, viva o cocida.", "Fresco", "Viva / Cocida", "Mar de Grau", "120.00", 10, "langosta.png"));
                productos.save(crearProducto("Ceviche Mixto", "Pescado y mariscos frescos del día.", "Fresco", "Porción individual", "Pesca del día", "38.00", 30, "ceviche.png"));
                productos.save(crearProducto("Camarones Jumbo", "Camarones jumbo seleccionados.", "Congelado", "Por kilo", "Piura", "65.00", 20, "camarones.png"));
                productos.save(crearProducto("Pulpo al Olivo", "Pulpo tierno en crema de aceituna.", "Fresco", "Plato preparado", "Pesca del día", "42.00", 15, "pulpo.png"));
            }
            agregarProductosNuevos();
        };
    }

    /** Agrega productos nuevos sin duplicar los que ya existen (compara por nombre). */
    private void agregarProductosNuevos() {
        Set<String> existentes = productos.findAll().stream()
                .map(p -> p.getNombre().toLowerCase())
                .collect(Collectors.toSet());
        List<Producto> nuevos = List.of(
                crearProducto("Choritos a la Chalaca", "Choros frescos con sarsa de cebolla, tomate, choclo y limón.", "Fresco", "Docena", "Callao", "28.00", 25, "choritos.webp"),
                crearProducto("Tiradito de Pescado", "Láminas de pescado fresco en crema de ají amarillo.", "Fresco", "Porción individual", "Pesca del día", "34.00", 20, "tiradito.jpg"),
                crearProducto("Leche de Tigre", "Concentrado de ceviche con trozos de pescado y canchita.", "Fresco", "Vaso 500 ml", "Pesca del día", "16.00", 40, "leche-de-tigre.jpg"),
                crearProducto("Jalea Mixta", "Pescado y mariscos fritos con yuca y sarsa criolla.", "Fresco", "Fuente para 2", "Pesca del día", "52.00", 15, "jalea.jpg"),
                crearProducto("Parihuela", "Sopa concentrada de pescados y mariscos al estilo norteño.", "Fresco", "Porción familiar", "Mar de Grau", "46.00", 12, "parihuela.jpg"),
                crearProducto("Chupe de Camarones", "Sopa cremosa de camarones con huevo, queso y leche.", "Fresco", "Porción individual", "Arequipa", "44.00", 4, "chupe-camarones.jpg"),
                crearProducto("Arroz con Mariscos", "Arroz meloso con mariscos, ají panca y culantro.", "Fresco", "Porción individual", "Pesca del día", "36.00", 25, "arroz-con-mariscos.jpg"),
                crearProducto("Chaufa de Mariscos", "Arroz chaufa salteado al wok con mariscos y cebollita china.", "Fresco", "Porción individual", "Pesca del día", "32.00", 25, "chaufa-mariscos.jpg"),
                crearProducto("Pescado Frito", "Filete de pescado frito con arroz, yuca y ensalada.", "Fresco", "Plato con guarnición", "Pesca del día", "30.00", 18, "pescado-frito.webp"),
                crearProducto("Pulpo Cocido", "Pulpo cocido y porcionado, listo para tus recetas.", "Congelado", "Paquete 1 kg", "Sechura", "58.00", 10, "pulpo.png"),
                crearProducto("Langostinos Pelados", "Langostinos pelados y desvenados, congelados al instante.", "Congelado", "Bolsa 500 g", "Tumbes", "42.00", 3, "camarones.png")
        );
        nuevos.stream()
                .filter(p -> !existentes.contains(p.getNombre().toLowerCase()))
                .forEach(productos::save);
    }

    private void cargarAdministrador() {
        Usuario admin = usuarios.findByEmail(correoAdmin.trim()).orElseGet(Usuario::new);
        admin.setNombre("Administrador");
        admin.setEmail(correoAdmin.trim());
        admin.setPassword(passwordEncoder.encode(passwordAdmin));
        admin.setRol("ADMIN");
        usuarios.save(admin);
    }

    private void cargarUsuarioDemo() {
        Usuario usuario = usuarios.findByEmail("usuario@mail.com").orElseGet(Usuario::new);
        usuario.setNombre("Usuario de prueba");
        usuario.setEmail("usuario@mail.com");
        usuario.setPassword(passwordEncoder.encode("123456"));
        usuario.setRol("USER");
        usuarios.save(usuario);
    }

    private Producto crearProducto(String nombre, String descripcion, String tipo, String presentacion,
                                   String origen, String precio, Integer stock, String imagen) {
        Producto producto = new Producto();
        producto.setNombre(nombre);
        producto.setDescripcion(descripcion);
        producto.setTipo(tipo);
        producto.setPresentacion(presentacion);
        producto.setOrigen(origen);
        producto.setPrecio(new BigDecimal(precio));
        producto.setStock(stock);
        producto.setImagen(imagen);
        producto.setActivo(true);
        return producto;
    }
}
