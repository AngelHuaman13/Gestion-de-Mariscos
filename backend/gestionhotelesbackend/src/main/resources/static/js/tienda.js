document.addEventListener('DOMContentLoaded', () => {
  const api = '/api';
  const grid = document.getElementById('productGrid');
  const cartItems = [];
  const money = value => 'S/ ' + Number(value).toFixed(2);
  let searchTimer;

  async function request(url, options = {}) {
    const response = await fetch(url, { headers: { 'Content-Type': 'application/json', ...(options.headers || {}) }, ...options });
    if (!response.ok) {
      let message = `Error ${response.status}`;
      try { message = (await response.json()).mensaje || message; } catch (_) {}
      throw new Error(message);
    }
    return response.status === 204 ? null : response.json();
  }

  // Seguimiento del último pedido creado en esta sesión.
  const trackingPanel = document.getElementById('orderTrackingPanel');
  const trackingKey = 'rinconcitoPedidoActual';
  let trackingInterval = null;
  const normalizeStatus = value => String(value || '').normalize('NFD').replace(/[\u0300-\u036f]/g, '').replace(/[_-]+/g, ' ').trim().toLowerCase();
  const trackingViews = {
    pendiente: { label: 'Pendiente', title: 'Tu pedido fue recibido', text: 'Tu pedido ha sido recibido. Pronto empezaremos a prepararlo.', image: '/img/atencion.png', alt: 'Atención al cliente recibiendo el pedido' },
    'en espera': { label: 'En espera', title: 'Tu pedido fue recibido', text: 'Tu pedido ha sido recibido. Pronto empezaremos a prepararlo.', image: '/img/atencion.png', alt: 'Atención al cliente recibiendo el pedido' },
    preparando: { label: 'Preparando', title: 'Estamos preparando tu pedido', text: '¡Estamos preparando tu pedido con mucho cuidado!', image: '/img/cocinero.png', alt: 'Cocinero preparando un pedido' },
    'en cocina': { label: 'En cocina', title: 'Estamos preparando tu pedido', text: '¡Estamos preparando tu pedido con mucho cuidado!', image: '/img/cocinero.png', alt: 'Cocinero preparando un pedido' },
    entregado: { label: 'Entregado', title: 'Tu pedido está listo', text: '¡Tu pedido está listo! Puedes recogerlo o esperar a nuestro repartidor.', image: '/img/platosmarinos.png', alt: 'Plato marino listo para entregar' },
    listo: { label: 'Listo', title: 'Tu pedido está listo', text: '¡Tu pedido está listo! Puedes recogerlo o esperar a nuestro repartidor.', image: '/img/platosmarinos.png', alt: 'Plato marino listo para entregar' },
    cancelado: { label: 'Cancelado', title: 'Pedido cancelado', text: 'El restaurante canceló este pedido. Comunícate con nosotros si necesitas ayuda.', image: '/img/atencion.png', alt: 'Atención al cliente' }
  };

  function showTracking(order, expectedId) {
    const rawStatus = order.estado ?? order.status ?? order.estadoPedido ?? 'Pendiente';
    const key = normalizeStatus(rawStatus);
    const view = trackingViews[key] || {
      label: String(rawStatus), title: 'Estamos actualizando tu pedido',
      text: `El estado actual es “${rawStatus}”. Seguiremos actualizando la información.`,
      image: '/img/atencion.png', alt: 'Seguimiento del pedido'
    };
    trackingPanel.hidden = false;
    document.getElementById('trackingOrderId').textContent = `#${order.idPedido ?? order.id ?? expectedId}`;
    document.getElementById('trackingImage').src = view.image;
    document.getElementById('trackingImage').alt = view.alt;
    document.getElementById('trackingTitle').textContent = view.title;
    document.getElementById('trackingDescription').textContent = view.text;
    document.getElementById('trackingState').textContent = view.label;

    if (['entregado', 'listo', 'cancelado'].includes(key) && trackingInterval) {
      clearInterval(trackingInterval);
      trackingInterval = null;
    }
  }

  async function refreshTrackedOrder(id) {
    try {
      const response = await fetch(`${api}/pedidos/${encodeURIComponent(id)}/seguimiento`);
      if (response.status === 404) {
        if (trackingInterval) clearInterval(trackingInterval);
        trackingInterval = null;
        localStorage.removeItem(trackingKey);
        document.getElementById('trackingTitle').textContent = 'No encontramos este pedido';
        document.getElementById('trackingDescription').textContent = 'Vuelve a realizar el pedido desde este navegador para seguir su estado.';
        return;
      }
      if (!response.ok) throw new Error('No se pudo consultar el estado del pedido.');
      showTracking(await response.json(), id);
    } catch (error) {
      document.getElementById('trackingDescription').textContent = error.message;
    }
  }

  function startOrderTracking(id) {
    if (!id) return;
    localStorage.setItem(trackingKey, id);
    trackingPanel.hidden = false;
    document.getElementById('trackingOrderId').textContent = `#${id}`;
    document.getElementById('trackingDescription').textContent = 'Consultando el estado de tu pedido…';
    if (trackingInterval) clearInterval(trackingInterval);
    refreshTrackedOrder(id);
    trackingInterval = setInterval(() => refreshTrackedOrder(id), 8000);
    setTimeout(() => trackingPanel.scrollIntoView({ behavior: 'smooth', block: 'center' }), 250);
  }

  const savedOrderId = localStorage.getItem(trackingKey);
  if (savedOrderId) startOrderTracking(savedOrderId);

  async function loadProducts(term = '') {
    grid.innerHTML = '<p class="text-center">Cargando productos…</p>';
    try {
      const products = await request(term ? `${api}/productos/buscar?nombre=${encodeURIComponent(term)}` : `${api}/productos`);
      allProducts = products;
      currentTerm = term;
      renderProducts();
    } catch (error) { grid.innerHTML = `<p class="text-center text-danger">No se pudieron cargar los productos: ${escapeText(error.message)}</p>`; }
  }

  // Filtros (Todos / Fresco / Congelado), orden y limite (data-limit en el grid)
  let allProducts = [];
  let currentTerm = '';
  const filterBar = document.getElementById('productFilters');
  const sortSelect = document.getElementById('productSort');
  const countLabel = document.getElementById('productCount');
  function renderProducts() {
    const tipo = filterBar?.querySelector('.active')?.dataset.filter || 'Todos';
    let list = tipo === 'Todos' ? [...allProducts] : allProducts.filter(p => p.tipo === tipo);
    const orden = sortSelect?.value || '';
    if (orden === 'precio-asc') list.sort((a, b) => a.precio - b.precio);
    else if (orden === 'precio-desc') list.sort((a, b) => b.precio - a.precio);
    else if (orden === 'nombre') list.sort((a, b) => String(a.nombre).localeCompare(b.nombre, 'es'));
    const limit = Number(grid.dataset.limit || 0);
    if (limit && !currentTerm) list = list.slice(0, limit);
    if (countLabel) countLabel.textContent = `${list.length} producto(s)`;
    grid.replaceChildren();
    if (!list.length) { grid.innerHTML = '<p class="text-center text-secondary py-4">No encontramos productos con esos filtros.</p>'; return; }
    list.forEach(product => grid.appendChild(productCard(product)));
  }
  filterBar?.addEventListener('click', event => {
    const chip = event.target.closest('[data-filter]'); if (!chip) return;
    filterBar.querySelectorAll('[data-filter]').forEach(b => b.classList.toggle('active', b === chip));
    renderProducts();
  });
  sortSelect?.addEventListener('change', renderProducts);

  function productCard(p) {
    const col = document.createElement('div'); col.className = 'col-12 col-sm-6 col-lg-3';
    const card = document.createElement('article'); card.className = 'card producto-card h-100';
    const wrap = document.createElement('div'); wrap.className = 'producto-img-wrap';
    const img = document.createElement('img'); img.className = 'card-img-top producto-img'; img.alt = p.nombre || 'Producto marino';
    img.src = p.imagen ? `/img/${encodeURIComponent(p.imagen)}` : '/img/placeholder.svg'; img.onerror = () => { img.onerror = null; img.src = '/img/placeholder.svg'; };
    wrap.appendChild(img);
    if (p.tipo) { const tag = document.createElement('span'); tag.className = 'producto-badge'; tag.textContent = p.tipo; wrap.appendChild(tag); }
    if (p.stock > 0 && p.stock <= 5) { const low = document.createElement('span'); low.className = 'stock-tag'; low.textContent = '¡Últimas unidades!'; wrap.appendChild(low); }
    const body = document.createElement('div'); body.className = 'card-body d-flex flex-column';
    const title = document.createElement('h3'); title.className = 'h5 card-title producto-nombre'; title.textContent = p.nombre;
    const desc = document.createElement('p'); desc.className = 'card-text producto-desc'; desc.textContent = p.descripcion || `${p.tipo || 'Marisco'} · ${p.origen || 'Costa peruana'}`;
    const details = document.createElement('p'); details.className = 'small text-muted'; details.textContent = `${p.presentacion || ''}${p.origen ? ' · ' + p.origen : ''}`;
    const row = document.createElement('div'); row.className = 'd-flex justify-content-between align-items-center mt-auto mb-3';
    const price = document.createElement('span'); price.className = 'producto-precio'; price.textContent = money(p.precio); row.appendChild(price);
    const button = document.createElement('button'); button.type = 'button'; button.className = 'btn btn-agregar w-100'; button.dataset.productId = p.idProducto; button.textContent = p.stock > 0 ? 'Agregar al carrito' : 'Sin stock'; button.disabled = p.stock <= 0;
    body.append(title, desc, details, row, button); card.append(wrap, body); col.appendChild(card); return col;
  }

  document.getElementById('searchInput').addEventListener('input', event => {
    clearTimeout(searchTimer); searchTimer = setTimeout(() => loadProducts(event.target.value.trim()), 250);
  });
  grid.addEventListener('click', async event => {
    const button = event.target.closest('[data-product-id]'); if (!button) return;
    try {
      const p = await request(`${api}/productos/${button.dataset.productId}`);
      const existing = cartItems.find(item => item.idProducto === p.idProducto);
      if (existing) { if (existing.cantidad >= p.stock) return showToast('No hay más unidades disponibles.'); existing.cantidad++; }
      else cartItems.push({ idProducto: p.idProducto, nombre: p.nombre, precio: Number(p.precio), imagen: p.imagen, cantidad: 1, stock: p.stock });
      renderCart(); showToast(`${p.nombre} agregado al carrito.`);
    } catch (error) { showToast(error.message); }
  });

  function renderCart() {
    const list = document.getElementById('cartItems'); list.replaceChildren();
    let count = 0, total = 0;
    cartItems.forEach(item => {
      count += item.cantidad; total += item.precio * item.cantidad;
      const li = document.createElement('li'); li.className = 'carrito-item';
      const img = document.createElement('img'); img.src = item.imagen ? `/img/${encodeURIComponent(item.imagen)}` : '/img/placeholder.svg'; img.onerror = () => { img.onerror = null; img.src = '/img/placeholder.svg'; }; img.alt = item.nombre;
      const info = document.createElement('div'); info.className = 'carrito-item-info';
      const name = document.createElement('div'); name.className = 'carrito-item-nombre'; name.textContent = item.nombre;
      const price = document.createElement('div'); price.className = 'carrito-item-precio'; price.textContent = `${money(item.precio)} c/u`;
      const qty = document.createElement('div'); qty.className = 'carrito-cantidad';
      const dec = cartAction('−', () => { item.cantidad--; if (!item.cantidad) cartItems.splice(cartItems.indexOf(item), 1); renderCart(); });
      const num = document.createElement('span'); num.textContent = item.cantidad;
      const inc = cartAction('+', () => { if (item.cantidad >= item.stock) return showToast('No hay más unidades disponibles.'); item.cantidad++; renderCart(); });
      qty.append(dec, num, inc); info.append(name, price, qty);
      const subtotal = document.createElement('strong'); subtotal.className = 'carrito-item-subtotal'; subtotal.textContent = money(item.precio * item.cantidad);
      li.append(img, info, subtotal); list.appendChild(li);
    });
    document.getElementById('cartCount').textContent = count;
    document.getElementById('cartTotal').textContent = money(total);
    document.getElementById('cartEmpty').hidden = cartItems.length > 0;
    document.getElementById('cartSummary').hidden = cartItems.length === 0;
  }
  function cartAction(label, action) { const b = document.createElement('button'); b.type = 'button'; b.textContent = label; b.addEventListener('click', action); return b; }
  document.getElementById('clearCart').addEventListener('click', () => { cartItems.length = 0; renderCart(); });
  const deliverySelect = document.getElementById('orderDelivery');
  const addressWrap = document.getElementById('deliveryAddressWrap');
  const addressInput = document.getElementById('orderAddress');
  const pickupNote = document.getElementById('pickupNote');
  function syncDeliveryFields() {
    const needsAddress = deliverySelect.value === 'Delivery';
    addressWrap.hidden = !needsAddress;
    pickupNote.hidden = needsAddress;
    addressInput.required = needsAddress;
  }
  deliverySelect.addEventListener('change', syncDeliveryFields);
  syncDeliveryFields();
  document.getElementById('checkoutButton').addEventListener('click', () => { document.getElementById('checkoutForm').hidden = false; document.getElementById('orderMessage').textContent = ''; syncDeliveryFields(); });
  document.getElementById('checkoutForm').addEventListener('submit', async event => {
    event.preventDefault(); const form = event.currentTarget; if (!form.reportValidity() || cartItems.length === 0) return;
    const message = document.getElementById('orderMessage');
    const submit = form.querySelector('button[type="submit"], button:not([type])');
    const payload = { nombreCliente: document.getElementById('orderName').value.trim(), telefono: document.getElementById('orderPhone').value.trim(), tipoEntrega: deliverySelect.value, direccion: deliverySelect.value === 'Delivery' ? addressInput.value.trim() : '', solicitarLlamada: document.getElementById('orderCallBack').checked, items: cartItems.map(({ idProducto, cantidad }) => ({ idProducto, cantidad })) };
    submit.disabled = true;
    try {
      const result = await request(`${api}/pedidos`, { method: 'POST', body: JSON.stringify(payload) });
      message.className = 'text-success mt-2';
      message.textContent = `Pedido #${result.idPedido} recibido. Estado: ${result.estado}. ${payload.solicitarLlamada ? 'Registramos tu solicitud de llamada para confirmar.' : 'El local debe confirmar la disponibilidad.'}`;
      startOrderTracking(result.idPedido);
      bootstrap.Offcanvas.getInstance(document.getElementById('cartPanel'))?.hide();
      cartItems.length = 0; renderCart(); form.reset(); syncDeliveryFields(); loadProducts(document.getElementById('searchInput').value.trim());
    } catch (error) { message.className = 'text-danger mt-2'; message.textContent = error.message; }
    finally { submit.disabled = false; }
  });

  const reservationForm = document.getElementById('reservationForm');
  const reservationDate = document.getElementById('reservationDate');
  const localNow = new Date(Date.now() - new Date().getTimezoneOffset() * 60000);
  if (reservationDate) reservationDate.min = localNow.toISOString().slice(0, 16);
  reservationForm?.addEventListener('submit', async event => {
    event.preventDefault();
    if (!reservationForm.reportValidity()) return;
    const message = document.getElementById('reservationMessage');
    const submit = document.getElementById('reservationSubmit');
    const requestedDate = new Date(reservationDate.value);
    if (requestedDate <= new Date()) { message.className = 'small text-danger'; message.textContent = 'Elige una fecha y hora futuras.'; return; }
    const payload = { nombre: document.getElementById('reservationName').value.trim(), telefono: document.getElementById('reservationPhone').value.trim(), fechaHora: reservationDate.value, personas: Number(document.getElementById('reservationGuests').value), comentario: document.getElementById('reservationNote').value.trim() };
    submit.disabled = true;
    try {
      const result = await request(`${api}/reservas`, { method: 'POST', body: JSON.stringify(payload) });
      message.className = 'small text-success';
      message.textContent = `Solicitud #${result.idReserva} recibida. La reserva está pendiente de confirmación por teléfono.`;
      reservationForm.reset();
    } catch (error) { message.className = 'small text-danger'; message.textContent = error.message; }
    finally { submit.disabled = false; }
  });
  document.getElementById('contactForm')?.addEventListener('submit', async event => {
    event.preventDefault();
    const f = event.currentTarget;
    const reglas = {
        cNombre: valor => valor !== '',
        cEmail: valor => /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(valor),
        cAsunto: valor => valor !== '',
        cMensaje: valor => valor !== ''
    };
    let valido = true;

    Object.keys(reglas).forEach(id => {
        const campo = document.getElementById(id);
        const error = f.querySelector(`[data-error="${id}"]`);
        const correcto = reglas[id](campo.value.trim());
        campo.classList.toggle('is-invalid', !correcto);
        error.style.display = correcto ? 'none' : 'block';
        if (!correcto) valido = false;
    });

    if (!valido) return;

    const message = document.getElementById('contactMessage');
    const payload = {
        nombre: document.getElementById('cNombre').value.trim(),
        email: document.getElementById('cEmail').value.trim(),
        asunto: document.getElementById('cAsunto').value.trim(),
        mensaje: document.getElementById('cMensaje').value.trim()
    };
    try {
        await request(`${api}/contacto`, { method: 'POST', body: JSON.stringify(payload) });
        message.className = 'text-success mt-3';
        message.textContent = 'Mensaje enviado. Gracias por escribirnos.';
        f.reset();
        Object.keys(reglas).forEach(id => {
            document.getElementById(id).classList.remove('is-invalid');
            f.querySelector(`[data-error="${id}"]`).style.display = 'none';
        });
    } catch (error) {
        message.className = 'text-danger mt-3';
        message.textContent = error.message;
    }
});
  function showToast(text) { const element = document.getElementById('shopToast'); document.getElementById('shopToastText').textContent = text; bootstrap.Toast.getOrCreateInstance(element, { delay: 1800 }).show(); }
  function escapeText(value) { const node = document.createElement('span'); node.textContent = value; return node.innerHTML; }
  loadProducts(); renderCart();
});
