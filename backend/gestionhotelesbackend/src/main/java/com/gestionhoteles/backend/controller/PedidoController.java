package com.gestionhoteles.backend.controller;
import com.gestionhoteles.backend.dto.CrearPedidoRequest;
import com.gestionhoteles.backend.entity.Pedido;
import com.gestionhoteles.backend.service.PedidoService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@RestController @RequestMapping("/api/pedidos") @RequiredArgsConstructor public class PedidoController {
 private final PedidoService service;
 private void exigirAdmin(HttpSession session) {
  if (!Boolean.TRUE.equals(session.getAttribute("admin"))) {
   throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Debes iniciar sesión como administrador.");
  }
 }
 @GetMapping public List<Pedido> listar(HttpSession session){exigirAdmin(session);return service.listar();}
 @GetMapping("/{id}") public Pedido obtener(@PathVariable Integer id,HttpSession session){exigirAdmin(session);return service.obtener(id);}
 @GetMapping("/{id}/seguimiento")
 public SeguimientoPedido seguimiento(@PathVariable Integer id, HttpSession session) {
  if (!Objects.equals(session.getAttribute("pedidoActualId"), id)) {
   throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No se encontró el pedido de esta sesión.");
  }
  Pedido pedido = service.obtener(id);
  return new SeguimientoPedido(pedido.getIdPedido(), pedido.getEstado(), pedido.getFechaPedido());
 }
 @PostMapping @ResponseStatus(HttpStatus.CREATED)
 public Pedido crear(@Valid @RequestBody CrearPedidoRequest req, HttpSession session){
  Pedido pedido = service.crear(req);
  session.setAttribute("pedidoActualId", pedido.getIdPedido());
  return pedido;
 }
 @PatchMapping("/{id}/estado") public Pedido cambiarEstado(@PathVariable Integer id,@RequestBody Map<String,String> body,HttpSession session){exigirAdmin(session);return service.cambiarEstado(id,body.getOrDefault("estado",""));}

 public record SeguimientoPedido(Integer idPedido, String estado, LocalDateTime fechaPedido) {}
}
