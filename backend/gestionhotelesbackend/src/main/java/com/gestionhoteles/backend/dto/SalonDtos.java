package com.gestionhoteles.backend.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** Objetos de entrada y salida del modulo de salon. */
public final class SalonDtos {

    private SalonDtos() {
    }

    public record MesaDto(Integer idMesa, Integer numero, String estado,
                          String estadoComanda, BigDecimal total) {
    }

    public record ItemDto(Integer idPlato, String nombre, String imagen, Integer cantidad,
                          BigDecimal precioUnitario, BigDecimal subtotal) {
    }

    public record ComandaDto(Integer idComanda, Integer idMesa, Integer numeroMesa, String estado,
                             LocalDateTime fecha, BigDecimal total, List<ItemDto> items) {
    }

    public record ItemRequest(Integer idPlato, Integer cantidad) {
    }

    public record GuardarComandaRequest(List<ItemRequest> items, boolean enviar) {
    }

    public record EstadoMesaRequest(String estado) {
    }
}
