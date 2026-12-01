package com.gestionhoteles.backend.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(name = "comanda_items")
@Getter
@Setter
@NoArgsConstructor
public class ComandaItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer idItem;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_comanda")
    private Comanda comanda;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_plato")
    private Plato plato;

    @Column(nullable = false)
    private Integer cantidad;

    /** Precio al momento de pedir, para que un cambio de carta no altere cuentas viejas. */
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal precioUnitario;

    public ComandaItem(Comanda comanda, Plato plato, Integer cantidad, BigDecimal precioUnitario) {
        this.comanda = comanda;
        this.plato = plato;
        this.cantidad = cantidad;
        this.precioUnitario = precioUnitario;
    }
}
