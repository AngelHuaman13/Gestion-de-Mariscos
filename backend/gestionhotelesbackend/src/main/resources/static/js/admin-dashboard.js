// =====================================================================
//  Dashboard administrativo - lee GET /api/admin/resumen y pinta la vista
// =====================================================================
(() => {
  const $ = id => document.getElementById(id);
  const message = $('dashMessage');

  const escapeHtml = v => String(v ?? '').replace(/[&<>"']/g,
      c => ({'&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'}[c]));
  const money = v => `S/ ${Number(v || 0).toFixed(2)}`;
  const toDate = v => (v ? new Date(v) : null);
  const fecha = v => { const d = toDate(v); return d ? d.toLocaleString('es-PE', {dateStyle: 'short', timeStyle: 'short'}) : '—'; };
  const hora = v => { const d = toDate(v); return d ? d.toLocaleTimeString('es-PE', {hour: '2-digit', minute: '2-digit'}) : ''; };
  const slug = t => String(t || '').toLowerCase().normalize('NFD').replace(/[̀-ͯ]/g, '').replace(/\s+/g, '-');
  const badge = estado => `<span class="status status-${slug(estado)}">${escapeHtml(estado || '—')}</span>`;
  const empty = (texto, cols) => cols
      ? `<tr><td colspan="${cols}" class="dash-empty">${texto}</td></tr>`
      : `<li class="dash-empty justify-content-center">${texto}</li>`;

  $('dashDate').textContent = new Date().toLocaleDateString('es-PE',
      {weekday: 'long', day: 'numeric', month: 'long', year: 'numeric'});

  function pintar(r) {
    const {pedidos, productos, mesas, reservas} = r;

    // Indicadores
    $('kpiVentas').textContent = money(pedidos.ventasHoy);
    $('kpiVentasNota').textContent = 'Sin contar pedidos cancelados';
    $('kpiPedidos').textContent = pedidos.hoy;
    $('kpiPedidosNota').textContent = `${pedidos.pendientes} pendiente(s) por atender`;
    $('kpiMesas').textContent = `${mesas.ocupadas} / ${mesas.total}`;
    $('kpiMesasNota').textContent = `${mesas.comandasActivas} comanda(s) activa(s)`;
    $('kpiReservas').textContent = reservas.hoy;
    $('kpiReservasNota').textContent = `${reservas.pendientes} por confirmar`;

    // Ultimos pedidos
    $('ultimosPedidos').innerHTML = pedidos.ultimos.length
      ? pedidos.ultimos.map(p => `<tr>
          <td><strong>#${escapeHtml(p.id)}</strong><div class="small text-secondary">${fecha(p.fecha)}</div></td>
          <td>${escapeHtml(p.cliente)}</td>
          <td>${escapeHtml(p.tipoEntrega)}</td>
          <td><strong>${money(p.total)}</strong></td>
          <td>${badge(p.estado)}</td></tr>`).join('')
      : empty('Todavía no hay pedidos de la tienda.', 5);

    // Mesas
    const pct = mesas.total ? Math.round((mesas.ocupadas / mesas.total) * 100) : 0;
    $('ocupacionTexto').textContent = `${pct}% ocupado`;
    $('ocupacionBarra').style.width = `${pct}%`;
    $('mesasLibres').textContent = mesas.libres;
    $('mesasOcupadas').textContent = mesas.ocupadas;
    $('comandasActivas').textContent = mesas.comandasActivas;

    // Reservas
    $('reservasPendientes').textContent = `${reservas.pendientes} por confirmar`;
    $('proximasReservas').innerHTML = reservas.proximas.length
      ? reservas.proximas.map(x => {
          const d = toDate(x.fechaHora);
          return `<li>
            <div class="dash-date"><strong>${d ? d.getDate() : '—'}</strong><small>${d ? d.toLocaleDateString('es-PE', {month: 'short'}) : ''}</small></div>
            <div class="dash-list-main"><strong>${escapeHtml(x.nombre)}</strong>
              <small><i class="bi bi-clock me-1"></i>${hora(x.fechaHora)} · <i class="bi bi-people me-1"></i>${escapeHtml(x.personas)} pers. · ${escapeHtml(x.telefono)}</small></div>
            ${badge(x.estado)}</li>`;
        }).join('')
      : empty('No hay reservas próximas.');

    // Pedidos por estado
    const estados = Object.entries(pedidos.porEstado || {});
    $('pedidosPorEstado').innerHTML = estados.length
      ? estados.map(([e, n]) => `<span class="status status-${slug(e)}">${escapeHtml(e)} · ${n}</span>`).join('')
      : '<span class="text-secondary small">Sin pedidos registrados.</span>';

    // Poco stock
    $('stockMinimo').textContent = `≤ ${productos.stockMinimo} unid.`;
    $('pocoStock').innerHTML = productos.pocoStock.length
      ? productos.pocoStock.map(p => `<li><div class="dash-list-main"><strong>${escapeHtml(p.nombre)}</strong></div>
          <span class="stock-badge">${escapeHtml(p.stock)} unid.</span></li>`).join('')
      : empty(`Todo en orden: ${productos.activos} de ${productos.total} productos activos con stock.`);
  }

  async function cargar() {
    message.hidden = false;
    message.className = 'alert alert-info';
    message.textContent = 'Cargando indicadores…';
    try {
      const res = await fetch('/api/admin/resumen');
      if (res.status === 401) { location.href = '/login'; return; }
      if (!res.ok) throw new Error('No se pudieron cargar los indicadores.');
      pintar(await res.json());
      message.hidden = true;
    } catch (e) {
      message.className = 'alert alert-danger';
      message.textContent = e.message;
    }
  }

  $('refreshDash').addEventListener('click', cargar);
  cargar();
})();
