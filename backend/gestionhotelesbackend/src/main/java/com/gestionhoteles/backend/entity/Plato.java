package com.gestionhoteles.backend.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/** Plato de la carta del salon (distinto de Producto, que es la tienda para llevar). */
@Entity
@Table(name = "platos")
@Getter
@Setter
@NoArgsConstructor
public class Plato {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer idPlato;

    @Column(nullable = false, length = 100)
    private String nombre;

    @Column(length = 255)
    private String descripcion;

    /** Entradas, Platos de fondo, Sopas, Bebidas, Postres */
    @Column(nullable = false, length = 40)
    private String categoria;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal precio;

    /** Nombre del archivo dentro de static/img/ */
    private String imagen;

    @Column(nullable = false)
    private Boolean activo = true;
}
