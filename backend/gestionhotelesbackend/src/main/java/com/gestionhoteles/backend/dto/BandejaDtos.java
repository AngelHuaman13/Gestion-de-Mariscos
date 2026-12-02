package com.gestionhoteles.backend.dto;

/** Objetos de entrada y salida de la bandeja de entrada del administrador. */
public final class BandejaDtos {

    private BandejaDtos() {
    }

    /** Lo que el administrador tiene pendiente de revisar. */
    public record ResumenBandeja(long mensajesNoLeidos, long reservasPendientes) {
    }

    public record MarcarLeidoRequest(Boolean leido) {
    }

    public record EstadoReservaRequest(String estado) {
    }
}
