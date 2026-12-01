package com.gestionhoteles.backend.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "mesas")
@Getter
@Setter
@NoArgsConstructor
public class Mesa {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer idMesa;

    @Column(nullable = false, unique = true)
    private Integer numero;

    /** LIBRE u OCUPADA */
    @Column(nullable = false, length = 15)
    private String estado = "LIBRE";
}
