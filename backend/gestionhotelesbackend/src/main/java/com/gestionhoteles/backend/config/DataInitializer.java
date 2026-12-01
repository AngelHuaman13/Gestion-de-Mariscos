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
        };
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
