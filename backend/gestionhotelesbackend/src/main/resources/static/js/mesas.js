/* mesas.js - Salon del restaurante (fase 1): mesas y pedido por mesa */
(() => {
    'use strict';

    const API = '/api/salon';
    const CATEGORIAS = ['Entradas', 'Platos de fondo', 'Sopas', 'Bebidas', 'Postres'];
    const ETIQUETAS = {
        ABIERTA: 'Tomando pedido',
        EN_COCINA: 'En cocina',
        LISTO: 'Listo para servir',
        SERVIDO: 'Servido'
    };
    const IMG_LIBRE = '/img/mesa-libre.jpg';
    const IMG_OCUPADA = '/img/mesa-ocupada.webp';
    const FALLBACK = "this.onerror=null;this.src='/img/placeholder.svg'";

    const $ = id => document.getElementById(id);
    const dinero = n => 'S/ ' + Number(n || 0).toFixed(2);
    const esc = s => String(s ?? '').replace(/[&<>"']/g, c => (
        { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]
    ));
    const rutaImg = archivo => '/img/' + encodeURIComponent(archivo || 'placeholder.svg');

    let mesas = [];
    let platos = [];
    let mesaActual = null;
    let comanda = null;
    let cantidades = new Map();
    let categoria = 'Todos';
    let modalAbierto = false;

    const modal = bootstrap.Modal.getOrCreateInstance($('mesaModal'));

    // ---------- Comunicacion con el servidor ----------

    async function pedir(url, opciones = {}) {
        const res = await fetch(url, {
            headers: { 'Content-Type': 'application/json' },
            ...opciones
        });
        if (res.status === 401) {
            $('avisoSesion').hidden = false;
            throw new Error('SESION');
        }
        if (res.status === 204) {
            return null;
        }
        const datos = await res.json().catch(() => null);
        if (!res.ok) {
            throw new Error((datos && datos.mensaje) || 'No se pudo completar la acción.');
        }
        return datos;
    }

    function mostrarError(e) {
        if (e && e.message === 'SESION') {
            return;
        }
        const aviso = $('avisoError');
        aviso.textContent = (e && e.message) || 'Ocurrió un error.';
        aviso.hidden = false;
        setTimeout(() => { aviso.hidden = true; }, 6000);
    }

    // ---------- Mesas ----------

    async function cargarMesas() {
        try {
            mesas = await pedir(API + '/mesas');
            $('avisoSesion').hidden = true;
            renderMesas();
        } catch (e) {
            mostrarError(e);
        }
    }

    function renderMesas() {
        const ocupadas = mesas.filter(m => m.estado === 'OCUPADA').length;
        $('resumenSalon').innerHTML =
            '<strong>' + (mesas.length - ocupadas) + '</strong> libres y <strong>' + ocupadas + '</strong> ocupadas';

        $('mesasGrid').innerHTML = mesas.map(m => {
            const ocupada = m.estado === 'OCUPADA';
            const detalle = ocupada && m.estadoComanda ? ' - ' + (ETIQUETAS[m.estadoComanda] || m.estadoComanda) : '';
            return '<button type="button" class="mesa ' + (ocupada ? 'ocupada' : 'libre') + '" data-id="' + m.idMesa + '">' +
                '<img src="' + (ocupada ? IMG_OCUPADA : IMG_LIBRE) + '" alt="Mesa ' + m.numero + (ocupada ? ' ocupada' : ' libre') + '" onerror="' + FALLBACK + '">' +
                '<span class="mesa-info">' +
                '<span class="mesa-num">Mesa ' + m.numero + '</span>' +
                '<span class="mesa-estado">' + (ocupada ? 'Ocupada' : 'Libre') + esc(detalle) + '</span>' +
                (ocupada && Number(m.total) > 0 ? '<span class="mesa-total">' + dinero(m.total) + '</span>' : '') +
                '</span></button>';
        }).join('');
    }

    // ---------- Ventana de la mesa ----------

    async function abrirMesa(id) {
        mesaActual = mesas.find(m => m.idMesa === id);
        if (!mesaActual) {
            return;
        }
        comanda = null;
        cantidades = new Map();
        categoria = 'Todos';
        $('mesaTitulo').textContent = 'Mesa ' + mesaActual.numero;
        $('msgPedido').textContent = '';
        modal.show();

        if (mesaActual.estado === 'OCUPADA') {
            await cargarPedido();
        } else {
            mostrarLibre();
        }
    }

    function mostrarLibre() {
        $('mesaSubtitulo').textContent = 'Libre';
        $('panelLibre').hidden = false;
        $('panelPedido').hidden = true;
    }

    async function ocuparMesa() {
        try {
            await pedir(API + '/mesas/' + mesaActual.idMesa + '/estado', {
                method: 'PUT',
                body: JSON.stringify({ estado: 'OCUPADA' })
            });
            await cargarMesas();
            mesaActual = mesas.find(m => m.idMesa === mesaActual.idMesa) || mesaActual;
            await cargarPedido();
        } catch (e) {
            mostrarError(e);
        }
    }

    async function cargarPedido() {
        try {
            if (platos.length === 0) {
                platos = await pedir(API + '/platos');
            }
            comanda = await pedir(API + '/mesas/' + mesaActual.idMesa + '/comanda');
            cantidades = new Map(((comanda && comanda.items) || []).map(i => [i.idPlato, i.cantidad]));
            $('panelLibre').hidden = true;
            $('panelPedido').hidden = false;
            renderCategorias();
            renderCarta();
            renderResumen();
        } catch (e) {
            mostrarError(e);
        }
    }

    const bloqueado = () => !!comanda && comanda.estado !== 'ABIERTA';

    // ---------- Carta ----------

    function renderCategorias() {
        const presentes = CATEGORIAS.filter(c => platos.some(p => p.categoria === c));
        const otras = [...new Set(platos.map(p => p.categoria))].filter(c => !CATEGORIAS.includes(c));
        const lista = ['Todos', ...presentes, ...otras];
        $('categorias').innerHTML = lista.map(c =>
            '<button type="button" class="cat" role="tab" data-cat="' + esc(c) + '" aria-selected="' + (c === categoria) + '">' + esc(c) + '</button>'
        ).join('');
    }

    function renderCarta() {
        const visibles = platos.filter(p => categoria === 'Todos' || p.categoria === categoria);
        const deshabilitado = bloqueado() ? 'disabled' : '';
        $('cartaGrid').innerHTML = visibles.map(p =>
            '<article class="plato" data-id="' + p.idPlato + '">' +
            '<img src="' + rutaImg(p.imagen) + '" alt="' + esc(p.nombre) + '" loading="lazy" onerror="' + FALLBACK + '">' +
            '<div class="plato-cuerpo">' +
            '<h3>' + esc(p.nombre) + '</h3>' +
            '<p class="plato-desc">' + esc(p.descripcion) + '</p>' +
            '<div class="plato-pie">' +
            '<span class="precio">' + dinero(p.precio) + '</span>' +
            '<div class="cant-ctrl" role="group" aria-label="Cantidad de ' + esc(p.nombre) + '">' +
            '<button type="button" class="menos" data-accion="menos" aria-label="Quitar uno" ' + deshabilitado + '>\u2212</button>' +
            '<output data-cant="' + p.idPlato + '">' + (cantidades.get(p.idPlato) || 0) + '</output>' +
            '<button type="button" class="mas" data-accion="mas" aria-label="Agregar uno" ' + deshabilitado + '>+</button>' +
            '</div></div></div></article>'
        ).join('');
    }

    function cambiarCantidad(idPlato, delta) {
        const nueva = Math.min(50, Math.max(0, (cantidades.get(idPlato) || 0) + delta));
        if (nueva === 0) {
            cantidades.delete(idPlato);
        } else {
            cantidades.set(idPlato, nueva);
        }
        const salida = $('cartaGrid').querySelector('[data-cant="' + idPlato + '"]');
        if (salida) {
            salida.textContent = nueva;
        }
        renderResumen();
    }

    // ---------- Resumen ----------

    function renderResumen() {
        let total = 0;
        const filas = [];
        cantidades.forEach((cant, id) => {
            const p = platos.find(x => x.idPlato === id);
            if (!p) {
                return;
            }
            const subtotal = Number(p.precio) * cant;
            total += subtotal;
            filas.push('<li><span>' + cant + ' \u00d7 ' + esc(p.nombre) + '</span><span>' + dinero(subtotal) + '</span></li>');
        });

        $('lineas').innerHTML = filas.length ? filas.join('') : '<li class="vacio">A\u00fan no hay platos en el pedido.</li>';
        $('totalTxt').textContent = dinero(total);

        const cerrado = bloqueado();
        $('btnGuardar').disabled = cerrado;
        $('btnEnviar').disabled = cerrado || cantidades.size === 0;
        $('mesaSubtitulo').textContent = comanda ? (ETIQUETAS[comanda.estado] || comanda.estado) : 'Ocupada';

        if (cerrado) {
            const msg = $('msgPedido');
            msg.className = 'msg';
            msg.textContent = 'El pedido ya est\u00e1 en cocina y no se puede editar desde aqu\u00ed.';
        }
    }

    function itemsParaEnviar() {
        return [...cantidades].filter(([, c]) => c > 0).map(([idPlato, cantidad]) => ({ idPlato, cantidad }));
    }

    async function guardar(enviar) {
        const msg = $('msgPedido');
        try {
            comanda = await pedir(API + '/mesas/' + mesaActual.idMesa + '/comanda', {
                method: 'PUT',
                body: JSON.stringify({ items: itemsParaEnviar(), enviar })
            });
            msg.className = 'msg ok';
            msg.textContent = enviar ? 'Pedido enviado a cocina.' : 'Pedido guardado.';
            renderCarta();
            renderResumen();
            if (enviar) {
                msg.className = 'msg ok';
                msg.textContent = 'Pedido enviado a cocina.';
            }
            await cargarMesas();
        } catch (e) {
            if (e.message !== 'SESION') {
                msg.className = 'msg error';
                msg.textContent = e.message;
            }
        }
    }

    async function liberar() {
        const tienePedido = comanda && comanda.items && comanda.items.length > 0;
        const aviso = tienePedido
            ? 'La mesa tiene un pedido. Si la liberas, el pedido se cancela. \u00bfContinuar?'
            : '\u00bfLiberar la mesa?';
        if (!window.confirm(aviso)) {
            return;
        }
        try {
            await pedir(API + '/mesas/' + mesaActual.idMesa + '/estado', {
                method: 'PUT',
                body: JSON.stringify({ estado: 'LIBRE' })
            });
            modal.hide();
            await cargarMesas();
        } catch (e) {
            mostrarError(e);
        }
    }

    // ---------- Eventos ----------

    $('mesasGrid').addEventListener('click', e => {
        const boton = e.target.closest('.mesa');
        if (boton) {
            abrirMesa(Number(boton.dataset.id));
        }
    });

    $('categorias').addEventListener('click', e => {
        const boton = e.target.closest('.cat');
        if (!boton) {
            return;
        }
        categoria = boton.dataset.cat;
        renderCategorias();
        renderCarta();
    });

    $('cartaGrid').addEventListener('click', e => {
        const boton = e.target.closest('button[data-accion]');
        if (!boton || boton.disabled) {
            return;
        }
        const id = Number(boton.closest('.plato').dataset.id);
        cambiarCantidad(id, boton.dataset.accion === 'mas' ? 1 : -1);
    });

    $('btnActualizar').addEventListener('click', () => {
        cargarMesas();
        if (modalAbierto && mesaActual && mesaActual.estado === 'OCUPADA') {
            cargarPedido();
        }
    });
    $('btnOcupar').addEventListener('click', ocuparMesa);
    $('btnGuardar').addEventListener('click', () => guardar(false));
    $('btnEnviar').addEventListener('click', () => guardar(true));
    $('btnLiberar').addEventListener('click', liberar);

    $('mesaModal').addEventListener('shown.bs.modal', () => { modalAbierto = true; });
    $('mesaModal').addEventListener('hidden.bs.modal', () => {
        modalAbierto = false;
        mesaActual = null;
        cargarMesas();
    });

    // Refresco automatico cada 15 s mientras no haya una mesa abierta
    setInterval(() => {
        if (!modalAbierto) {
            cargarMesas();
        }
    }, 15000);

    cargarMesas();
})();
