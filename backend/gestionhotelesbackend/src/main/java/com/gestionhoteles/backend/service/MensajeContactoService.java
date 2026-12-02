package com.gestionhoteles.backend.service;

import com.gestionhoteles.backend.entity.MensajeContacto;
import com.gestionhoteles.backend.exception.ResourceNotFoundException;
import com.gestionhoteles.backend.repository.MensajeContactoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class MensajeContactoService {

    /** Como en un correo: lo más reciente arriba. */
    private static final Sort RECIENTES_PRIMERO = Sort.by(Sort.Direction.DESC, "fechaEnvio", "idMensaje");

    private final MensajeContactoRepository repo;

    /** Guarda lo que envía el formulario de Contacto de la tienda. */
    public MensajeContacto guardar(MensajeContacto m) {
        m.setIdMensaje(null);
        m.setFechaEnvio(null); // la fecha la pone el servidor al guardar
        m.setLeido(false);     // todo mensaje nuevo llega sin leer
        return repo.save(m);
    }

    public List<MensajeContacto> listar() {
        return repo.findAll(RECIENTES_PRIMERO);
    }

    public long contarNoLeidos() {
        return repo.countByLeidoFalse();
    }

    @Transactional
    public MensajeContacto marcarLeido(Integer id, boolean leido) {
        MensajeContacto mensaje = buscar(id);
        mensaje.setLeido(leido);
        return repo.save(mensaje);
    }

    @Transactional
    public void eliminar(Integer id) {
        repo.delete(buscar(id));
    }

    private MensajeContacto buscar(Integer id) {
        return repo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("No existe el mensaje #" + id + "."));
    }
}
