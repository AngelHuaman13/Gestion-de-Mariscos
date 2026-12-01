package com.gestionhoteles.backend.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

/** Pedido de una mesa. */
@Entity
@Table(name = "comandas")
@Getter
@Setter
@NoArgsConstructor
public class Comanda {

    /** Estados en los que la mesa todavia tiene un pedido sin cobrar. */
    public static final List<String> ACTIVAS = List.of("ABIERTA", "EN_COCINA", "LISTO", "SERVIDO");

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer idComanda;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_mesa")
    private Mesa mesa;

    /** ABIERTA, EN_COCINA, LISTO, SERVIDO, PAGADA, CANCELADA */
    @Column(nullable = false, length = 15)
    private String estado = "ABIERTA";

    @Column(nullable = false)
    private LocalDateTime fecha;

    @OneToMany(mappedBy = "comanda", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ComandaItem> items = new ArrayList<>();

    @PrePersist
    void antesDeGuardar() {
        if (fecha == null) {
            fecha = LocalDateTime.now(ZoneId.of("America/Lima"));
        }
    }
}
