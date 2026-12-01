package com.gestionhoteles.backend.service;

import com.gestionhoteles.backend.dto.SalonDtos.*;
import com.gestionhoteles.backend.entity.Comanda;
import com.gestionhoteles.backend.entity.ComandaItem;
import com.gestionhoteles.backend.entity.Mesa;
import com.gestionhoteles.backend.entity.Plato;
import com.gestionhoteles.backend.exception.BadRequestException;
import com.gestionhoteles.backend.exception.ResourceNotFoundException;
import com.gestionhoteles.backend.repository.ComandaRepository;
import com.gestionhoteles.backend.repository.MesaRepository;
import com.gestionhoteles.backend.repository.PlatoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class SalonService {

    private final MesaRepository mesas;
    private final PlatoRepository platos;
    private final ComandaRepository comandas;

    // ---------- Carta ----------

    public List<Plato> listarPlatos() {
        return platos.findByActivoTrueOrderByCategoriaAscNombreAsc();
    }

    // ---------- Mesas ----------

    @Transactional(readOnly = true)
    public List<MesaDto> listarMesas() {
        return mesas.findAllByOrderByNumeroAsc().stream().map(this::mesaADto).toList();
    }

    @Transactional(readOnly = true)
    public List<ComandaDto> listarComandasActivas() {
        return comandas.findAll().stream()
                .filter(c -> Comanda.ACTIVAS.contains(c.getEstado()))
                .filter(c -> c.getItems() != null && !c.getItems().isEmpty())
                .sorted((a, b) -> b.getFecha().compareTo(a.getFecha()))
                .map(this::comandaADto)
                .toList();
    }

    /**
     * OCUPADA: abre un pedido si la mesa no tenia uno.
     * LIBRE: cancela el pedido activo (en fases siguientes lo reemplaza el cobro en caja).
     */
    @Transactional
    public MesaDto cambiarEstado(Integer idMesa, String estado) {
        Mesa mesa = buscarMesa(idMesa);

        if ("OCUPADA".equals(estado)) {
            mesa.setEstado("OCUPADA");
            if (comandaActiva(idMesa).isEmpty()) {
                Comanda nueva = new Comanda();
                nueva.setMesa(mesa);
                nueva.setEstado("ABIERTA");
                comandas.save(nueva);
            }
        } else if ("LIBRE".equals(estado)) {
            comandaActiva(idMesa).ifPresent(c -> c.setEstado("CANCELADA"));
            mesa.setEstado("LIBRE");
        } else {
            throw new BadRequestException("Estado de mesa no válido.");
        }

        mesas.save(mesa);
        return mesaADto(mesa);
    }

    // ---------- Pedido de la mesa ----------

    @Transactional(readOnly = true)
    public Optional<ComandaDto> obtenerComanda(Integer idMesa) {
        buscarMesa(idMesa);
        return comandaActiva(idMesa).map(this::comandaADto);
    }

    @Transactional
    public ComandaDto guardarComanda(Integer idMesa, GuardarComandaRequest req) {
        Mesa mesa = buscarMesa(idMesa);
        if (!"OCUPADA".equals(mesa.getEstado())) {
            throw new BadRequestException("Primero ocupa la mesa.");
        }

        Comanda comanda = comandaActiva(idMesa)
                .orElseThrow(() -> new BadRequestException("La mesa no tiene un pedido abierto."));
        if (!"ABIERTA".equals(comanda.getEstado())) {
            throw new BadRequestException("Este pedido ya fue enviado a cocina y no se puede editar.");
        }

        Map<Integer, Integer> pedido = new LinkedHashMap<>();
        if (req != null && req.items() != null) {
            for (ItemRequest it : req.items()) {
                if (it == null || it.idPlato() == null || it.cantidad() == null) {
                    continue;
                }
                if (it.cantidad() < 0 || it.cantidad() > 50) {
                    throw new BadRequestException("La cantidad debe estar entre 0 y 50.");
                }
                if (it.cantidad() > 0) {
                    pedido.merge(it.idPlato(), it.cantidad(), Integer::sum);
                }
            }
        }

        comanda.getItems().clear();
        for (Map.Entry<Integer, Integer> e : pedido.entrySet()) {
            Plato plato = platos.findById(e.getKey())
                    .filter(p -> Boolean.TRUE.equals(p.getActivo()))
                    .orElseThrow(() -> new BadRequestException("Hay un plato que ya no está disponible."));
            comanda.getItems().add(new ComandaItem(comanda, plato, e.getValue(), plato.getPrecio()));
        }

        if (req != null && req.enviar()) {
            if (comanda.getItems().isEmpty()) {
                throw new BadRequestException("Agrega al menos un plato antes de enviar a cocina.");
            }
            comanda.setEstado("EN_COCINA");
        }

        comandas.save(comanda);
        return comandaADto(comanda);
    }

    // ---------- Apoyo ----------

    private Mesa buscarMesa(Integer id) {
        return mesas.findById(id).orElseThrow(() -> new ResourceNotFoundException("La mesa no existe."));
    }

    private Optional<Comanda> comandaActiva(Integer idMesa) {
        return comandas.findFirstByMesaIdMesaAndEstadoInOrderByFechaDesc(idMesa, Comanda.ACTIVAS);
    }

    private BigDecimal total(Comanda c) {
        return c.getItems().stream()
                .map(i -> i.getPrecioUnitario().multiply(BigDecimal.valueOf(i.getCantidad())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private MesaDto mesaADto(Mesa m) {
        Optional<Comanda> c = comandaActiva(m.getIdMesa());
        return new MesaDto(
                m.getIdMesa(),
                m.getNumero(),
                m.getEstado(),
                c.map(Comanda::getEstado).orElse(null),
                c.map(this::total).orElse(BigDecimal.ZERO));
    }

    private ComandaDto comandaADto(Comanda c) {
        List<ItemDto> items = c.getItems().stream()
                .map(i -> new ItemDto(
                        i.getPlato().getIdPlato(),
                        i.getPlato().getNombre(),
                        i.getPlato().getImagen(),
                        i.getCantidad(),
                        i.getPrecioUnitario(),
                        i.getPrecioUnitario().multiply(BigDecimal.valueOf(i.getCantidad()))))
                .toList();
        return new ComandaDto(
                c.getIdComanda(),
                c.getMesa().getIdMesa(),
                c.getMesa().getNumero(),
                c.getEstado(),
                c.getFecha(),
                total(c),
                items);
    }
}
