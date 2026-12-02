package com.gestionhoteles.backend.service;

import com.gestionhoteles.backend.dto.ResumenAdminDto;
import com.gestionhoteles.backend.dto.ResumenAdminDto.*;
import com.gestionhoteles.backend.entity.Comanda;
import com.gestionhoteles.backend.entity.Mesa;
import com.gestionhoteles.backend.entity.Pedido;
import com.gestionhoteles.backend.entity.Producto;
import com.gestionhoteles.backend.entity.Reserva;
import com.gestionhoteles.backend.repository.ComandaRepository;
import com.gestionhoteles.backend.repository.MesaRepository;
import com.gestionhoteles.backend.repository.PedidoRepository;
import com.gestionhoteles.backend.repository.ProductoRepository;
import com.gestionhoteles.backend.repository.ReservaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.stream.Collectors;

/** Calcula los indicadores generales del dashboard administrativo. */
@Service
@RequiredArgsConstructor
public class DashboardService {

    /** Productos con stock igual o menor a este valor se marcan como "poco stock". */
    public static final int STOCK_MINIMO = 5;
    private static final int LIMITE_LISTAS = 5;
    private static final ZoneId LIMA = ZoneId.of("America/Lima");
    private static final List<String> PEDIDOS_PENDIENTES = List.of("Pendiente", "En espera");

    private final PedidoRepository pedidos;
    private final ProductoRepository productos;
    private final MesaRepository mesas;
    private final ComandaRepository comandas;
    private final ReservaRepository reservas;

    @Transactional(readOnly = true)
    public ResumenAdminDto resumen() {
        LocalDateTime ahora = LocalDateTime.now(LIMA);
        LocalDate hoy = ahora.toLocalDate();
        LocalDateTime inicio = hoy.atStartOfDay();
        LocalDateTime fin = hoy.plusDays(1).atStartOfDay();

        return new ResumenAdminDto(
                resumenPedidos(inicio, fin),
                resumenProductos(),
                resumenMesas(),
                resumenReservas(inicio, fin, ahora));
    }

    // ---------- Pedidos (tienda: delivery / recojo) ----------

    private Pedidos resumenPedidos(LocalDateTime inicio, LocalDateTime fin) {
        List<Pedido> todos = pedidos.findAllByOrderByFechaPedidoDesc();
        List<Pedido> deHoy = todos.stream()
                .filter(p -> enRango(p.getFechaPedido(), inicio, fin))
                .toList();

        BigDecimal ventasHoy = deHoy.stream()
                .filter(p -> !"Cancelado".equals(p.getEstado()))
                .map(Pedido::getTotal)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        long pendientes = todos.stream()
                .filter(p -> PEDIDOS_PENDIENTES.contains(p.getEstado()))
                .count();

        Map<String, Long> porEstado = todos.stream()
                .filter(p -> p.getEstado() != null)
                .collect(Collectors.groupingBy(Pedido::getEstado, TreeMap::new, Collectors.counting()));

        List<PedidoItem> ultimos = todos.stream()
                .limit(LIMITE_LISTAS)
                .map(p -> new PedidoItem(p.getIdPedido(), p.getNombreCliente(), p.getTipoEntrega(),
                        p.getEstado(), p.getTotal(), p.getFechaPedido()))
                .toList();

        return new Pedidos(deHoy.size(), pendientes, ventasHoy, porEstado, ultimos);
    }

    // ---------- Productos ----------

    private Productos resumenProductos() {
        List<Producto> lista = productos.findAll();
        long activos = lista.stream().filter(p -> Boolean.TRUE.equals(p.getActivo())).count();

        List<ProductoItem> pocoStock = lista.stream()
                .filter(p -> Boolean.TRUE.equals(p.getActivo()))
                .filter(p -> p.getStock() != null && p.getStock() <= STOCK_MINIMO)
                .sorted(Comparator.comparing(Producto::getStock))
                .map(p -> new ProductoItem(p.getIdProducto(), p.getNombre(), p.getStock()))
                .toList();

        return new Productos(activos, lista.size(), STOCK_MINIMO, pocoStock);
    }

    // ---------- Mesas (salón) ----------

    private Mesas resumenMesas() {
        List<Mesa> lista = mesas.findAll();
        long ocupadas = lista.stream().filter(m -> "OCUPADA".equals(m.getEstado())).count();
        long comandasActivas = comandas.findAll().stream()
                .filter(c -> Comanda.ACTIVAS.contains(c.getEstado()))
                .count();
        return new Mesas(lista.size(), lista.size() - ocupadas, ocupadas, comandasActivas);
    }

    // ---------- Reservas ----------

    private Reservas resumenReservas(LocalDateTime inicio, LocalDateTime fin, LocalDateTime ahora) {
        List<Reserva> lista = reservas.findAll();

        long hoy = lista.stream().filter(r -> enRango(r.getFechaHora(), inicio, fin)).count();
        long pendientes = lista.stream()
                .filter(r -> r.getEstado() != null && r.getEstado().startsWith("Pendiente"))
                .count();

        List<ReservaItem> proximas = lista.stream()
                .filter(r -> r.getFechaHora() != null && !r.getFechaHora().isBefore(ahora))
                .filter(r -> r.getEstado() == null || !r.getEstado().startsWith("Cancel"))
                .sorted(Comparator.comparing(Reserva::getFechaHora))
                .limit(LIMITE_LISTAS)
                .map(r -> new ReservaItem(r.getIdReserva(), r.getNombre(), r.getTelefono(),
                        r.getFechaHora(), r.getPersonas(), r.getEstado()))
                .toList();

        return new Reservas(hoy, pendientes, proximas);
    }

    private static boolean enRango(LocalDateTime fecha, LocalDateTime inicio, LocalDateTime fin) {
        return fecha != null && !fecha.isBefore(inicio) && fecha.isBefore(fin);
    }
}
