/* Bandeja de entrada del administrador.
   - Mensajes que llegan desde el formulario «Contacto» de la tienda.
   - Solicitudes de «Reserva tu mesa».
   Los datos vienen de /api/admin/bandeja (requiere sesión de administrador). */
document.addEventListener('DOMContentLoaded', () => {
  const API = '/api/admin/bandeja';
  const PENDIENTE = 'Pendiente de confirmación';
  const ESTADOS_RESERVA = [PENDIENTE, 'Confirmada', 'Cancelada'];

  const datos = { mensajes: [], reservas: [] };
  const filtros = { mensajes: 'todos', reservas: 'todas' };
  let mensajeAEliminar = null;

  const $ = id => document.getElementById(id);
  const messagesList = $('messagesList');
  const reservationsBody = $('reservationsBody');
  const pageMessage = $('pageMessage');
  const refreshButton = $('refreshInbox');
  const deleteModal = new bootstrap.Modal($('deleteModal'));

  const escapeHtml = value => String(value ?? '').replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
  const plural = (n, uno, varios) => `${n} ${n === 1 ? uno : varios}`;
  const capital = texto => texto.charAt(0).toUpperCase() + texto.slice(1);

  // ---------- Fechas (el backend envía LocalDateTime: "2026-12-01T20:45:12") ----------
  function toDate(value) {
    if (!value) return null;
    if (Array.isArray(value)) return new Date(value[0], (value[1] || 1) - 1, value[2] || 1, value[3] || 0, value[4] || 0, value[5] || 0);
    const partes = /^(\d{4})-(\d{2})-(\d{2})[T ](\d{2}):(\d{2})(?::(\d{2}))?/.exec(String(value));
    if (partes) return new Date(+partes[1], +partes[2] - 1, +partes[3], +partes[4], +partes[5], +(partes[6] || 0));
    const fecha = new Date(value);
    return Number.isNaN(fecha.getTime()) ? null : fecha;
  }
  const mismoDia = (a, b) => a.toDateString() === b.toDateString();
  const hora = fecha => fecha.toLocaleTimeString('es-PE', { hour: '2-digit', minute: '2-digit' });
  const diaCorto = fecha => fecha.toLocaleDateString('es-PE', { day: '2-digit', month: '2-digit', year: 'numeric' });
  const diaLargo = fecha => capital(fecha.toLocaleDateString('es-PE', {
    weekday: 'long', day: 'numeric', month: 'long',
    ...(fecha.getFullYear() !== new Date().getFullYear() ? { year: 'numeric' } : {})
  }));
  function cuando(value) {
    const fecha = toDate(value);
    if (!fecha) return '—';
    const hoy = new Date();
    const ayer = new Date(hoy.getFullYear(), hoy.getMonth(), hoy.getDate() - 1);
    if (mismoDia(fecha, hoy)) return `Hoy · ${hora(fecha)}`;
    if (mismoDia(fecha, ayer)) return `Ayer · ${hora(fecha)}`;
    return `${diaCorto(fecha)} · ${hora(fecha)}`;
  }

  // ---------- Comunicación con el backend ----------
  async function api(ruta, opciones = {}) {
    const response = await fetch(API + ruta, { ...opciones, headers: { 'Content-Type': 'application/json', ...(opciones.headers || {}) } });
    if (response.status === 401) {
      location.href = '/login';
      throw new Error('Tu sesión terminó. Vuelve a iniciar sesión.');
    }
    if (!response.ok) {
      let mensaje = `Error ${response.status}`;
      try { mensaje = (await response.json()).mensaje || mensaje; } catch (_) { /* respuesta sin JSON */ }
      throw new Error(mensaje);
    }
    return response.status === 204 ? null : response.json();
  }

  async function cargar() {
    mostrarAviso('info', 'Cargando la bandeja…');
    refreshButton.disabled = true;
    try {
      const [mensajes, reservas] = await Promise.all([api('/mensajes'), api('/reservas')]);
      datos.mensajes = Array.isArray(mensajes) ? mensajes : [];
      datos.reservas = Array.isArray(reservas) ? reservas : [];
      pageMessage.hidden = true;
      pintar();
    } catch (error) {
      mostrarAviso('danger', `No se pudo cargar la bandeja: ${error.message}`);
    } finally {
      refreshButton.disabled = false;
    }
  }

  function mostrarAviso(tipo, texto) {
    pageMessage.className = `alert alert-${tipo}`;
    pageMessage.textContent = texto;
    pageMessage.hidden = false;
  }

  function avisoBreve(texto) {
    $('inboxToastText').textContent = texto;
    bootstrap.Toast.getOrCreateInstance($('inboxToast'), { delay: 2600 }).show();
  }

  // ---------- Pintado ----------
  function pintar() {
    pintarResumen();
    pintarMensajes();
    pintarReservas();
  }

  function pintarResumen() {
    const noLeidos = datos.mensajes.filter(m => !m.leido).length;
    const pendientes = datos.reservas.filter(r => r.estado === PENDIENTE).length;
    $('inboxSummary').textContent = `${plural(noLeidos, 'mensaje sin leer', 'mensajes sin leer')} · ${plural(pendientes, 'reserva por confirmar', 'reservas por confirmar')}`;
    ponerContador($('badgeMensajes'), noLeidos);
    ponerContador($('badgeReservas'), pendientes);
    const total = noLeidos + pendientes;
    document.title = `${total ? `(${total}) ` : ''}Bandeja de entrada | Administración`;
  }

  function ponerContador(badge, cantidad) {
    badge.textContent = cantidad;
    badge.hidden = cantidad === 0;
  }

  const vacio = (icono, texto) => `<div class="inbox-empty"><i class="bi ${icono}" aria-hidden="true"></i><p>${escapeHtml(texto)}</p></div>`;
  const iniciales = nombre => String(nombre || '').trim().split(/\s+/).slice(0, 2).map(p => p.charAt(0).toUpperCase()).join('') || '?';

  function pintarMensajes() {
    const lista = filtros.mensajes === 'sin-leer' ? datos.mensajes.filter(m => !m.leido) : datos.mensajes;
    if (!lista.length) {
      messagesList.innerHTML = datos.mensajes.length
        ? vacio('bi-check2-circle', 'No tienes mensajes sin leer. ¡Todo al día!')
        : vacio('bi-envelope-open', 'Todavía no llegan mensajes del formulario de contacto.');
      return;
    }
    messagesList.innerHTML = lista.map(m => {
      const asunto = m.asunto || '(Sin asunto)';
      const responder = `mailto:${m.email}?subject=${encodeURIComponent(`Re: ${asunto}`)}`;
      const botonLeido = m.leido
        ? '<i class="bi bi-envelope me-1"></i>Marcar como no leído'
        : '<i class="bi bi-envelope-check me-1"></i>Marcar como leído';
      return `<article class="message-card${m.leido ? '' : ' unread'}" data-id="${escapeHtml(m.idMensaje)}">
        <div class="message-head">
          <div class="message-avatar" aria-hidden="true">${escapeHtml(iniciales(m.nombre))}</div>
          <div class="message-from">
            <strong class="message-name">${escapeHtml(m.nombre)}</strong>${m.leido ? '' : '<span class="new-pill">Nuevo</span>'}
            <a class="message-email" href="mailto:${escapeHtml(m.email)}">${escapeHtml(m.email)}</a>
          </div>
          <time class="message-date" datetime="${escapeHtml(m.fechaEnvio)}">${escapeHtml(cuando(m.fechaEnvio))}</time>
        </div>
        <h3 class="message-subject">${escapeHtml(asunto)}</h3>
        <p class="message-body">${escapeHtml(m.mensaje)}</p>
        <div class="message-actions">
          <a class="btn btn-sm btn-reply" href="${escapeHtml(responder)}" data-action="responder"><i class="bi bi-reply me-1"></i>Responder por correo</a>
          <button type="button" class="btn btn-sm btn-outline-secondary" data-action="leido">${botonLeido}</button>
          <button type="button" class="btn btn-sm btn-outline-danger" data-action="eliminar"><i class="bi bi-trash3 me-1"></i>Eliminar</button>
        </div>
      </article>`;
    }).join('');
  }

  const claseEstado = estado => ({ [PENDIENTE]: 'estado-pendiente', Confirmada: 'estado-confirmada', Cancelada: 'estado-cancelada' }[estado] || '');
  const telefonoParaLlamar = telefono => String(telefono || '').replace(/[^\d+]/g, '');
  function enlaceWhatsapp(telefono) {
    let digitos = String(telefono || '').replace(/\D/g, '');
    if (digitos.length === 9 && digitos.startsWith('9')) digitos = `51${digitos}`; // celular peruano
    return digitos.length >= 11 ? `https://wa.me/${digitos}` : '';
  }

  function pintarReservas() {
    const lista = filtros.reservas === 'pendientes' ? datos.reservas.filter(r => r.estado === PENDIENTE) : datos.reservas;
    if (!lista.length) {
      const contenido = datos.reservas.length
        ? vacio('bi-check2-circle', 'No hay reservas por confirmar. ¡Todo al día!')
        : vacio('bi-calendar2-heart', 'Todavía no hay solicitudes de reserva de mesa.');
      reservationsBody.innerHTML = `<tr><td colspan="6">${contenido}</td></tr>`;
      return;
    }
    const ahora = new Date();
    reservationsBody.innerHTML = lista.map(r => {
      const visita = toDate(r.fechaHora);
      const estados = ESTADOS_RESERVA.includes(r.estado) ? ESTADOS_RESERVA : [r.estado, ...ESTADOS_RESERVA];
      const opciones = estados.map(e => `<option value="${escapeHtml(e)}"${e === r.estado ? ' selected' : ''}>${escapeHtml(e)}</option>`).join('');
      const whatsapp = enlaceWhatsapp(r.telefono);
      const fechaVisita = visita
        ? `<div class="reservation-when">${escapeHtml(diaLargo(visita))}</div><div class="small text-secondary">${escapeHtml(hora(visita))}${visita < ahora ? ' · ya pasó' : ''}</div>`
        : '—';
      return `<tr class="${claseEstado(r.estado)}">
        <td><strong>#${escapeHtml(r.idReserva)}</strong><div class="small text-secondary">Recibida: ${escapeHtml(cuando(r.fechaSolicitud))}</div></td>
        <td>
          <strong>${escapeHtml(r.nombre)}</strong>
          <div><a class="phone-link" href="tel:${escapeHtml(telefonoParaLlamar(r.telefono))}"><i class="bi bi-telephone me-1"></i>${escapeHtml(r.telefono)}</a></div>
          ${whatsapp ? `<a class="whatsapp-link" href="${escapeHtml(whatsapp)}" target="_blank" rel="noopener"><i class="bi bi-whatsapp"></i>WhatsApp</a>` : ''}
        </td>
        <td>${fechaVisita}</td>
        <td><span class="guests-pill"><i class="bi bi-people me-1"></i>${escapeHtml(plural(Number(r.personas) || 0, 'persona', 'personas'))}</span></td>
        <td><div class="reservation-note">${r.comentario ? escapeHtml(r.comentario) : '<span class="text-secondary">—</span>'}</div></td>
        <td><select class="form-select form-select-sm reservation-status ${claseEstado(r.estado)}" data-id="${escapeHtml(r.idReserva)}" aria-label="Estado de la reserva #${escapeHtml(r.idReserva)}">${opciones}</select></td>
      </tr>`;
    }).join('');
  }

  // ---------- Acciones sobre los mensajes ----------
  async function marcarLeido(mensaje, leido, avisar) {
    try {
      Object.assign(mensaje, await api(`/mensajes/${mensaje.idMensaje}`, { method: 'PATCH', body: JSON.stringify({ leido }) }));
      if (avisar) avisoBreve(leido ? 'Mensaje marcado como leído.' : 'Mensaje marcado como no leído.');
    } catch (error) {
      avisoBreve(error.message);
    } finally {
      pintar();
    }
  }

  messagesList.addEventListener('click', event => {
    const boton = event.target.closest('[data-action]');
    if (!boton) return;
    const mensaje = datos.mensajes.find(m => String(m.idMensaje) === boton.closest('.message-card').dataset.id);
    if (!mensaje) return;
    switch (boton.dataset.action) {
      case 'responder': // abre el correo; si no estaba leído, queda como leído
        if (!mensaje.leido) marcarLeido(mensaje, true, false);
        break;
      case 'leido':
        boton.disabled = true;
        marcarLeido(mensaje, !mensaje.leido, true);
        break;
      case 'eliminar':
        mensajeAEliminar = mensaje;
        $('deleteName').textContent = mensaje.nombre;
        $('deleteSubject').textContent = `«${mensaje.asunto}»`;
        deleteModal.show();
        break;
    }
  });

  $('confirmDelete').addEventListener('click', async () => {
    if (!mensajeAEliminar) return;
    const boton = $('confirmDelete');
    boton.disabled = true;
    try {
      await api(`/mensajes/${mensajeAEliminar.idMensaje}`, { method: 'DELETE' });
      datos.mensajes = datos.mensajes.filter(m => m !== mensajeAEliminar);
      deleteModal.hide();
      pintar();
      avisoBreve('Mensaje eliminado.');
    } catch (error) {
      avisoBreve(error.message);
    } finally {
      boton.disabled = false;
    }
  });
  $('deleteModal').addEventListener('hidden.bs.modal', () => { mensajeAEliminar = null; });

  // ---------- Acciones sobre las reservas ----------
  reservationsBody.addEventListener('change', async event => {
    const select = event.target.closest('.reservation-status');
    if (!select) return;
    const reserva = datos.reservas.find(r => String(r.idReserva) === select.dataset.id);
    if (!reserva) return;
    select.disabled = true;
    try {
      Object.assign(reserva, await api(`/reservas/${reserva.idReserva}`, { method: 'PATCH', body: JSON.stringify({ estado: select.value }) }));
      avisoBreve(`Reserva #${reserva.idReserva} de ${reserva.nombre}: ${reserva.estado}.`);
    } catch (error) {
      avisoBreve(error.message);
    } finally {
      pintar();
    }
  });

  // ---------- Filtros, pestañas y botón Actualizar ----------
  document.querySelectorAll('input[name="filtroMensajes"]').forEach(input =>
    input.addEventListener('change', () => { filtros.mensajes = input.value; pintarMensajes(); }));
  document.querySelectorAll('input[name="filtroReservas"]').forEach(input =>
    input.addEventListener('change', () => { filtros.reservas = input.value; pintarReservas(); }));

  // /admin/bandeja#reservas abre directamente la pestaña de reservas (y #mensajes la de mensajes).
  function abrirPestañaDelEnlace() {
    if (location.hash === '#reservas') bootstrap.Tab.getOrCreateInstance($('tabReservas')).show();
    if (location.hash === '#mensajes') bootstrap.Tab.getOrCreateInstance($('tabMensajes')).show();
  }
  abrirPestañaDelEnlace();
  window.addEventListener('hashchange', abrirPestañaDelEnlace);
  $('tabMensajes').addEventListener('shown.bs.tab', () => history.replaceState(null, '', '#mensajes'));
  $('tabReservas').addEventListener('shown.bs.tab', () => history.replaceState(null, '', '#reservas'));

  refreshButton.addEventListener('click', cargar);
  cargar();
});
