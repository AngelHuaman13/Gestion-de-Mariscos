package com.gestionhoteles.backend.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/** Indicadores del dashboard administrativo (GET /api/admin/resumen). */
public record ResumenAdminDto(
        Pedidos pedidos,
        Productos productos,
        Mesas mesas,
        Reservas reservas) {

    public record Pedidos(long hoy, long pendientes, BigDecimal ventasHoy,
                          Map<String, Long> porEstado, List<PedidoItem> ultimos) {}

    public record PedidoItem(Integer id, String cliente, String tipoEntrega,
                             String estado, BigDecimal total, LocalDateTime fecha) {}

    public record Productos(long activos, long total, int stockMinimo,
                            List<ProductoItem> pocoStock) {}

    public record ProductoItem(Integer id, String nombre, Integer stock) {}

    public record Mesas(long total, long libres, long ocupadas, long comandasActivas) {}

    public record Reservas(long hoy, long pendientes, List<ReservaItem> proximas) {}

    public record ReservaItem(Integer id, String nombre, String telefono,
                              LocalDateTime fechaHora, Integer personas, String estado) {}
}
