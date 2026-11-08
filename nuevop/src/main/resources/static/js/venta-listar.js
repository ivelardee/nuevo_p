let ventaIdSeleccionada = null;
let ventaDetalleSeleccionada = null;
let modalDetalle, modalNuevaVenta, modalSeleccionarCotizacion, modalQrPago;
let productosAgregados = [];
let productosDisponibles = [];
let seriesComprobante = [];
let cotizacionesVenta = [];
let claveDescuentoAutorizada = '';

document.addEventListener('DOMContentLoaded', function() {
modalDetalle = new bootstrap.Modal(document.getElementById('modalDetalleVenta'), { focus: false });
const editor = document.getElementById('modalNuevaVenta');
modalNuevaVenta = editor.classList.contains('pos-inline')
    ? { show() { editor.scrollIntoView({block: 'start', behavior: 'smooth'}); }, hide() {} }
    : new bootstrap.Modal(editor, { focus: false });
modalSeleccionarCotizacion = new bootstrap.Modal(document.getElementById('modalSeleccionarCotizacion'));
modalQrPago = new bootstrap.Modal(document.getElementById('modalQrPago'), { focus: false });
document.getElementById('posConfigurarCaja')?.addEventListener('click', () => {
    const panel = document.getElementById('configurarCaja');
    if (panel) panel.open = true;
    document.getElementById('cajaPanel')?.scrollIntoView({block: 'start', behavior: 'smooth'});
    document.getElementById('cajaActiva')?.focus({preventScroll: true});
});
document.getElementById('formNuevaVenta')?.addEventListener('submit', event => event.preventDefault());
document.getElementById('clienteDocumento')?.addEventListener('input', () => {
    if (document.getElementById('clienteDocumento').value.trim()) {
        document.getElementById('sinCliente').value = 'false';
    }
});
document.addEventListener('click', event => {
    const cotizacionButton = event.target.closest('.seleccionar-cotizacion-venta');
    if (cotizacionButton) seleccionarCotizacionVenta(cotizacionButton.dataset.id);

    const eliminarProductoButton = event.target.closest('.eliminar-producto-venta');
    if (eliminarProductoButton) eliminarProducto(Number(eliminarProductoButton.dataset.id));

});
document.addEventListener('change', event => {
    if (event.target.matches('.venta-producto-cantidad')) {
        actualizarCantidadProductoVenta(Number(event.target.dataset.id), event.target.value);
    }
});

cargarSeriesComprobante();
if (!editor.classList.contains('pos-inline')) cargarProductos().then(() => {
    const cotizacionId = document.getElementById('cotizacionId')?.value;
    if (cotizacionId) cargarCotizacionEnVenta(cotizacionId);
});
});

// ========== NUEVA VENTA ==========
async function abrirModalNuevaVenta() {
if (!document.getElementById("cajaActiva")?.value) { Swal.fire("Abre una caja", "Selecciona tienda, responsable, turno y monto inicial.", "info"); return; }
resetearFormularioNuevaVenta();
window.actualizarVendedorCaja?.();
await cargarProductos();
modalNuevaVenta.show();
}

function resetearFormularioNuevaVenta() {
document.getElementById('formNuevaVenta').reset();
const btnGuardarVenta = document.getElementById('btnGuardarVenta');
if (btnGuardarVenta) {
    btnGuardarVenta.disabled = false;
    btnGuardarVenta.innerHTML = '<i class="bi bi-check-circle me-1"></i> Guardar Venta';
}
productosAgregados = [];
actualizarTablaProductos();
actualizarTotal();
document.getElementById('nombreCliente').value = '';
document.getElementById('clienteHelp').innerHTML = '';
document.getElementById('montoRecibido').value = '';
document.getElementById('vueltoVenta').value = '0.00';
document.getElementById('pagoEfectivoBox').style.display = 'none';
document.querySelectorAll?.('[data-mixto], #mixtoRecibido, [id^=ref]').forEach(input=>input.value='');
const mixtoBox=document.getElementById('pagoMixtoBox');if(mixtoBox)mixtoBox.hidden=true;
document.getElementById('notaVenta').value = '';
document.getElementById('cotizacionId').value = '';
document.getElementById('sinCliente').value = 'false';
document.getElementById('tipoDescuento').value = 'NINGUNO';
document.getElementById('valorDescuento').value = '0';
document.getElementById('valorDescuento').disabled = true;
claveDescuentoAutorizada = '';
}

async function cargarCotizacionEnVenta(id) {
const response = await fetch(`/cotizaciones/api/cargar/${id}`);
const data = await response.json();
if (data.status !== 'success') return Swal.fire('Error', data.message, 'error');
document.getElementById('clienteDocumento').value = data.cotizacion.documentoCliente || '';
document.getElementById('nombreCliente').value = data.cotizacion.nombreCliente || '';
document.getElementById('notaVenta').value = data.cotizacion.observacion || '';
productosAgregados = data.productos.map(p => {
    const disponible = productosDisponibles.find(x => Number(x.id) === Number(p.id));
    return {...p, ofertaCantidad: disponible ? disponible.ofertaCantidad : p.ofertaCantidad, ofertaPrecio: disponible ? disponible.ofertaPrecio : p.ofertaPrecio, precio: disponible ? Number(disponible.precioPromocional || disponible.precio) : p.precio,
        porcentajePromocion: disponible ? Number(disponible.porcentajePromocion || 0) : 0,
        nombrePromocion: disponible ? disponible.nombrePromocion : null, stock: disponible ? disponible.stock : 0};
});
const sinStock = productosAgregados.find(p => Number(p.stock) < Number(p.cantidad));
if (sinStock) {
    productosAgregados = [];
    return Swal.fire('Stock insuficiente', `${sinStock.nombre} requiere ${sinStock.cantidad} y solo hay ${sinStock.stock}.`, 'warning');
}
document.getElementById('tipoDescuento').value = 'NINGUNO';
document.getElementById('valorDescuento').value = '0';
actualizarTablaProductos();
actualizarTotal();
document.getElementById('cotizacionId').value = id;
document.getElementById('sinCliente').value = 'false';
modalSeleccionarCotizacion?.hide();
modalNuevaVenta.show();
}

function usarSinCliente() {
document.getElementById('clienteDocumento').value = '';
document.getElementById('nombreCliente').value = 'CLIENTE GENERAL';
document.getElementById('clienteHelp').innerHTML = '<span class="text-secondary">Venta sin cliente registrado</span>';
document.getElementById('sinCliente').value = 'true';
}

async function abrirSelectorCotizaciones() {
try {
    cotizacionesVenta = await (await fetch('/cotizaciones/api/activas')).json();
    renderCotizacionesVenta(cotizacionesVenta);
    modalSeleccionarCotizacion.show();
} catch (error) {
    Swal.fire('Error', 'No se pudieron cargar las cotizaciones.', 'error');
}
}

function renderCotizacionesVenta(lista) {
const body = document.getElementById('cotizacionesVentaBody');
if (!lista.length) {
    body.innerHTML = '<tr><td colspan="5" class="text-center text-muted py-4">No hay cotizaciones activas y vigentes</td></tr>';
    return;
}
body.innerHTML = lista.map(c => `<tr><td class="fw-bold">${escapeHtml(c.numero)}</td><td>${escapeHtml(c.cliente || 'CLIENTE GENERAL')}</td><td>${c.vence || 'Sin vencimiento'}</td><td class="text-end fw-bold">S/ ${Number(c.total || 0).toFixed(2)}</td><td class="text-end"><button type="button" class="btn btn-sm btn-primary rounded-0 seleccionar-cotizacion-venta" data-id="${c.id}"><i class="bi bi-download me-1"></i>Cargar</button></td></tr>`).join('');
}

function filtrarCotizacionesVenta() {
const consulta = document.getElementById('buscarCotizacionVenta').value.toLowerCase().trim();
renderCotizacionesVenta(cotizacionesVenta.filter(c => String(c.numero || '').toLowerCase().includes(consulta) || String(c.cliente || '').toLowerCase().includes(consulta)));
}

async function seleccionarCotizacionVenta(id) {
if (productosAgregados.length) {
    const confirmacion = await Swal.fire({title:'¿Reemplazar productos?', text:'Se reemplazarán los productos actuales por los de la cotización.', icon:'warning', showCancelButton:true, confirmButtonText:'Cargar'});
    if (!confirmacion.isConfirmed) return;
}
await cargarCotizacionEnVenta(id);
}

async function cargarSeriesComprobante() {
try {
    const response = await fetch('/ventas/api/series-comprobante');
    seriesComprobante = await response.json();
    const select = document.getElementById('serieComprobante');
    select.innerHTML = '<option value="">Seleccione...</option>';
    seriesComprobante.forEach(serie => {
        select.innerHTML += `<option value="${serie.id}">${serie.nombre}</option>`;
    });
    if (seriesComprobante.length === 1) select.value = String(seriesComprobante[0].id);
} catch (error) {
    console.error('Error cargando series:', error);
}
}

async function cargarProductos() {
let cargado = false;
try {
    const response = await fetch('/productos/api/listar');
    if (!response.ok) throw new Error('No se pudieron cargar los productos');
    productosDisponibles = (await response.json()).filter(p => Number(p.estado) === 1);
    const cajaId = document.getElementById('cajaActiva')?.value;
    // El catálogo trae el stock general. Cuando hay una caja abierta,
    // reemplazamos ese valor por el stock específico de la tienda.
    let stock = productosDisponibles.map(p => ({ id: p.id, stock: Number(p.stock || 0) }));
    if (cajaId) {
        const respuesta = await fetch(`/ventas/caja/${encodeURIComponent(cajaId)}/stock`);
        if (!respuesta.ok) throw new Error('No se pudo consultar el stock de la sucursal');
        stock = await respuesta.json();
    }
    productosDisponibles.forEach(p => p.stock = Number(stock.find(i => Number(i.id) === Number(p.id))?.stock || 0));
    sincronizarPreciosCarrito();
    const select = document.getElementById('productoSelect');
    select.innerHTML = '<option value="">-- Seleccione un producto --</option>';
    if (productosDisponibles && productosDisponibles.length > 0) {
        productosDisponibles.forEach(prod => {
            const promo = Number(prod.porcentajePromocion || 0);
            select.innerHTML += `<option value="${prod.id}" data-precio="${prod.precioPromocional || prod.precio}" data-stock="${prod.stock}" data-promo="${promo}" data-promo-nombre="${escapeHtml(prod.nombrePromocion || '')}">${escapeHtml(prod.nombre)}${promo > 0 ? ` - PROMO ${promo}%` : ''}</option>`;
        });
    }
    if (productosAgregados.length) { actualizarTablaProductos(); actualizarTotal(); }
    cargado = true;
} catch (error) {
    productosDisponibles = [];
    document.getElementById('lectorMensaje').textContent = error.message;
    console.error('Error cargando productos:', error);
}
renderTarjetasProductos();
return cargado;
}

function sincronizarPreciosCarrito() {
    productosAgregados = productosAgregados.map(p => {
        const actual = productosDisponibles.find(x => Number(x.id) === Number(p.id));
        return actual ? {...p, precio: Number(actual.precioPromocional ?? actual.precio),
            ofertaCantidad: actual.ofertaCantidad, ofertaPrecio: actual.ofertaPrecio,
            porcentajePromocion: Number(actual.porcentajePromocion || 0), nombrePromocion: actual.nombrePromocion,
            stock: actual.stock} : p;
    });
}

async function buscarCliente() {
const documento = document.getElementById('clienteDocumento').value.trim();
document.getElementById('sinCliente').value = 'false';
if (!documento) {
    Swal.fire('Advertencia', 'Ingrese un número de documento', 'warning');
    return;
}

const helpElement = document.getElementById('clienteHelp');
const nombreElement = document.getElementById('nombreCliente');

try {
    let response = await fetch(`/ventas/cliente/${documento}`);
    let data = await response.json();

    if (data.existe) {
        nombreElement.value = data.nombre;
        nombreElement.title = data.nombre || '';
        helpElement.innerHTML = '<span class="text-success">✓ Cliente encontrado en el sistema</span>';
    } else {
        response = await fetch(`/ventas/buscar-cliente/${documento}`);
        data = await response.json();
        
        let nombre = null;
        if (data.nombre_completo) nombre = data.nombre_completo;
        else if (data.razon_social) nombre = data.razon_social;
        else if (data.nombres) nombre = [
            data.nombres,
            data.apellidos,
            data.apellido_paterno || data.apellidoPaterno,
            data.apellido_materno || data.apellidoMaterno
        ].filter(Boolean).join(' ');
        
        if (nombre) {
            nombre = nombre.replace(/\s+/g, ' ').trim();
            nombreElement.value = nombre;
            nombreElement.title = nombre;
            helpElement.innerHTML = '<span class="text-success">✓ Cliente consultado en RENIEC</span>';
        } else {
            nombreElement.value = '';
            nombreElement.title = '';
            helpElement.innerHTML = '<span class="text-danger">✗ Cliente no encontrado</span>';
        }
    }
} catch (error) {
    console.error('Error:', error);
    helpElement.innerHTML = '<span class="text-danger">✗ Error en la búsqueda</span>';
}
}

function toggleFormasPago() {
document.getElementById('formaPago').value = 'CONTADO';
actualizarPagoEfectivo();
}

function obtenerMontoCobrarHoy() {
return calcularResumenVenta().total;
}

function actualizarPagoEfectivo() {
const box = document.getElementById('pagoEfectivoBox');
if (!box) return;
const esEfectivo = document.getElementById('metodoPagoVenta').value === 'EFECTIVO';
window.pagoMixtoActualizar?.(obtenerMontoCobrarHoy());
const montoCobrar = obtenerMontoCobrarHoy();
box.style.display = esEfectivo && montoCobrar > 0 ? 'flex' : 'none';
document.getElementById('montoCobrarHelp').textContent = `Monto a cobrar: S/ ${montoCobrar.toFixed(2)}`;
const recibido = parseFloat(document.getElementById('montoRecibido').value) || 0;
document.getElementById('vueltoVenta').value = Math.max(0, recibido - montoCobrar).toFixed(2);
}

function manejarMetodoPagoVenta() {
actualizarPagoEfectivo();
const metodoPago = document.getElementById('metodoPagoVenta').value;
mostrarModalQrPago(metodoPago, obtenerMontoCobrarHoy());
}


function mostrarModalQrPago(metodoPago, monto) {
if (metodoPago !== 'YAPE' && metodoPago !== 'PLIN') return;
document.getElementById('qrMetodoPago').textContent = metodoPago === 'YAPE' ? 'Yape' : 'Plin';
document.getElementById('qrMontoPago').textContent = `S/ ${Number(monto || 0).toFixed(2)}`;
modalQrPago.show();
}

// Calcular y mostrar simulación de cuotas


function agregarProducto() {
const select = document.getElementById('productoSelect');
const productoId = select.value;
const cantidad = parseInt(document.getElementById('cantidadProducto').value);
const option = select.selectedOptions[0];

if (!productoId) {
    Swal.fire('Advertencia', 'Seleccione un producto', 'warning');
    return;
}

const precio = parseFloat(option.getAttribute('data-precio'));
const stock = parseInt(option.getAttribute('data-stock'));
const porcentajePromocion = parseFloat(option.getAttribute('data-promo')) || 0;
const nombrePromocion = option.getAttribute('data-promo-nombre') || '';

if (!Number.isInteger(cantidad) || cantidad <= 0) {
    Swal.fire('Advertencia', 'Ingrese una cantidad válida', 'warning');
    return;
}

const productoExistente = productosAgregados.find(p => p.id === parseInt(productoId));
const cantidadTotal = cantidad + (productoExistente ? productoExistente.cantidad : 0);

if (cantidadTotal > stock) {
    Swal.fire('Advertencia', `Stock insuficiente. Disponible: ${stock}`, 'warning');
    return;
}

if (productoExistente) {
    productoExistente.cantidad += cantidad;
} else {
    productosAgregados.push({
        id: parseInt(productoId),
        nombre: option.textContent,
        precio: precio,
        ofertaCantidad: productosDisponibles.find(p => Number(p.id) === Number(productoId))?.ofertaCantidad,
        ofertaPrecio: productosDisponibles.find(p => Number(p.id) === Number(productoId))?.ofertaPrecio,
        cantidad: cantidad,
        stock: stock,
        porcentajePromocion: porcentajePromocion,
        nombrePromocion: nombrePromocion
    });
}

actualizarTablaProductos();
actualizarTotal();
document.getElementById('cantidadProducto').value = '1';
select.value = '';


}

function eliminarProducto(productoId) {
productosAgregados = productosAgregados.filter(p => p.id !== productoId);
actualizarTablaProductos();
actualizarTotal();


}

function actualizarTablaProductos() {
const tbody = document.getElementById('bodyProductos');
const contador = document.getElementById('posCantidad');
const unidades = productosAgregados.reduce((sum, producto) => sum + Number(producto.cantidad), 0);
if (contador) contador.textContent = `${unidades} unidad${unidades === 1 ? '' : 'es'}`;
if (productosAgregados.length === 0) {
    tbody.innerHTML = '<tr><td colspan="5" class="text-center text-muted py-3"><div class="pos-cart-empty"><i class="bi bi-basket2" aria-hidden="true"></i><strong>Tu carrito está vacío</strong><span>Selecciona productos del catálogo para comenzar.</span></div></td></tr>';
    return;
}

tbody.innerHTML = productosAgregados.map(prod => `
    <tr>
        <td>${escapeHtml(prod.nombre)}${prod.ofertaCantidad && prod.ofertaPrecio ? `<small class="d-block text-success">${prod.ofertaCantidad} por S/ ${Number(prod.ofertaPrecio).toFixed(2)}</small>` : ''}${prod.porcentajePromocion > 0 ? `<small class="d-block text-success fw-bold">${escapeHtml(prod.nombrePromocion || 'Promocion')} (-${prod.porcentajePromocion}%)</small>` : ''}</td>
        <td class="text-center">S/ ${prod.precio.toFixed(2)}</td>
        <td class="text-center">
            <input type="number" min="1" max="${Number.isFinite(Number(prod.stock)) ? prod.stock : prod.cantidad}"
                   class="form-control form-control-sm rounded-0 text-center mx-auto venta-producto-cantidad"
                   value="${prod.cantidad}"
                   data-id="${prod.id}">
        </td>
        <td class="text-end fw-bold">S/ ${subtotalProducto(prod).toFixed(2)}</td>
        <td class="text-center">
            <button type="button" class="btn btn-sm btn-outline-danger rounded-0 eliminar-producto-venta" data-id="${prod.id}" aria-label="Quitar ${escapeHtml(prod.nombre)}">
                <i class="bi bi-trash"></i>
            </button>
        </td>
    </tr>
`).join('');
}

function actualizarCantidadProductoVenta(productoId, valor) {
const producto = productosAgregados.find(p => Number(p.id) === Number(productoId));
if (!producto) return;
const cantidad = Math.floor(Number(valor));
const stock = Number(producto.stock);
if (!Number.isFinite(cantidad) || cantidad < 1) {
    Swal.fire('Cantidad inválida', 'La cantidad debe ser mayor a cero.', 'warning');
    actualizarTablaProductos();
    return;
}
if (Number.isFinite(stock) && cantidad > stock) {
    Swal.fire('Stock insuficiente', `Disponible: ${stock}`, 'warning');
    actualizarTablaProductos();
    return;
}
producto.cantidad = cantidad;
actualizarTablaProductos();
actualizarTotal();
}

function actualizarTotal() {
const tipo = document.getElementById('tipoDescuento').value;
const valorInput = document.getElementById('valorDescuento');
valorInput.disabled = tipo === 'NINGUNO';
if (tipo === 'NINGUNO') valorInput.value = '0';
const resumen = calcularResumenVenta();
document.getElementById('subtotalVenta').textContent = `S/ ${resumen.subtotal.toFixed(2)}`;
document.getElementById('descuentoVenta').textContent = `S/ ${resumen.descuento.toFixed(2)}`;
document.getElementById('totalVenta').textContent = `S/ ${resumen.total.toFixed(2)}`;
document.getElementById('descuentoHelp').textContent = resumen.error || '';

const formaPago = 'CONTADO';

actualizarPagoEfectivo();
}

function subtotalProducto(prod) {
    const cantidad = Number(prod.cantidad);
    const unitario = Math.round(Number(prod.precio) * 100);
    const normal = unitario * cantidad;
    const grupo = Number(prod.ofertaCantidad), precio = Math.round(Number(prod.ofertaPrecio) * 100);
    if (Number.isInteger(grupo) && grupo >= 2 && precio > 0 && cantidad >= grupo)
        return Math.min(normal, Math.floor(cantidad / grupo) * precio + (cantidad % grupo) * unitario) / 100;
    return normal / 100;
}

function calcularResumenVenta() {
const subtotal = productosAgregados.reduce((sum, prod) => sum + (prod.precio * prod.cantidad), 0);
const base = productosAgregados.reduce((sum, prod) => sum + subtotalProducto(prod), 0);
const tipo = document.getElementById('tipoDescuento')?.value || 'NINGUNO';
const valor = Math.max(0, Number(document.getElementById('valorDescuento')?.value || 0));
let manual = 0;
let error = '';
if (tipo === 'PORCENTAJE') {
    if (valor > 100) error = 'El porcentaje no puede superar 100%.';
    manual = Math.round(base * Math.min(valor, 100)) / 100;
} else if (tipo === 'MONTO') {
    if (valor > base) error = 'El descuento no puede superar el subtotal.';
    manual = Math.min(valor, base);
}
return {subtotal, descuento: subtotal - base + manual, total: Math.max(0, base - manual), error};
}

async function solicitarClaveDescuento() {
const tipo = document.getElementById('tipoDescuento').value;
if (tipo === 'NINGUNO') {
    claveDescuentoAutorizada = '';
    actualizarTotal();
    return;
}
const resultado = await Swal.fire({
    title: 'Autorizar descuento manual',
    input: 'password',
    inputLabel: 'Ingrese la clave gestionada en Descuentos y Promociones',
    showCancelButton: true,
    confirmButtonText: 'Autorizar',
    cancelButtonText: 'Cancelar',
    inputValidator: value => !value ? 'Ingrese la clave de autorizacion.' : undefined
});
if (!resultado.isConfirmed) {
    document.getElementById('tipoDescuento').value = 'NINGUNO';
    document.getElementById('valorDescuento').value = '0';
    claveDescuentoAutorizada = '';
    actualizarTotal();
    return;
}
const response = await fetch('/promociones/validar-clave', {
    method: 'POST', headers: {'Content-Type':'application/json'}, body: JSON.stringify({clave: resultado.value})
});
const data = await response.json();
if (!data.valida) {
    document.getElementById('tipoDescuento').value = 'NINGUNO';
    document.getElementById('valorDescuento').value = '0';
    claveDescuentoAutorizada = '';
    actualizarTotal();
    return Swal.fire('Clave incorrecta', 'No se aplicara el descuento manual.', 'error');
}
claveDescuentoAutorizada = resultado.value;
actualizarTotal();
Swal.fire({toast:true,position:'top-end',timer:1300,showConfirmButton:false,icon:'success',title:'Descuento autorizado'});
}

async function guardarNuevaVenta() {
const btnGuardarVenta = document.getElementById('btnGuardarVenta');
if (!document.getElementById('cajaActiva')?.value) {
    Swal.fire('Abre una caja', 'Selecciona una caja antes de confirmar la venta.', 'info');
    document.getElementById('configurarCaja')?.scrollIntoView({block: 'start', behavior: 'smooth'});
    return;
}
const documento = document.getElementById('clienteDocumento').value.trim();
const nombre = document.getElementById('nombreCliente').value.trim();
const serieId = document.getElementById('serieComprobante').value;
const formaPago = 'CONTADO';
const sinCliente = document.getElementById('sinCliente').value === 'true';

if ((!sinCliente && (!documento || !nombre)) || !serieId || productosAgregados.length === 0) {
    Swal.fire('Advertencia', 'Complete todos los campos requeridos', 'warning');
    return;
}


const resumen = calcularResumenVenta();
if (resumen.error) {
    Swal.fire('Descuento inválido', resumen.error, 'warning');
    return;
}
if (resumen.total <= 0) {
    Swal.fire('Total inválido', 'El total de la venta debe ser mayor a cero.', 'warning');
    return;
}
if (document.getElementById('tipoDescuento').value !== 'NINGUNO' && !claveDescuentoAutorizada) {
    Swal.fire('Descuento no autorizado', 'Ingrese la clave para aplicar el descuento manual.', 'warning');
    return;
}
const total = resumen.total;
const pagoInicial = 0;
const metodoPago = document.getElementById('metodoPagoVenta').value;
const montoCobrar = total;
const montoRecibido = metodoPago === 'EFECTIVO' ? parseFloat(document.getElementById('montoRecibido').value) : null;


if ((formaPago === 'CONTADO' || pagoInicial > 0) && !metodoPago) {
    Swal.fire('Método de pago requerido', 'Seleccione el método utilizado para realizar el pago.', 'warning');
    return;
}
if (metodoPago === 'EFECTIVO' && montoCobrar > 0 && (!Number.isFinite(montoRecibido) || montoRecibido < montoCobrar)) {
    Swal.fire('Efectivo insuficiente', `Debe recibir al menos S/ ${montoCobrar.toFixed(2)}.`, 'warning');
    return;
}

if (btnGuardarVenta) {
    btnGuardarVenta.disabled = true;
    btnGuardarVenta.innerHTML = '<span class="spinner-border spinner-border-sm me-2"></span>Guardando...';
}

let pagos;
try { if (metodoPago === 'MIXTO') pagos = window.pagoMixtoLeer(total); }
catch (error) { if(btnGuardarVenta) {btnGuardarVenta.disabled=false;btnGuardarVenta.textContent='Guardar Venta';} Swal.fire('Revisa el pago',error.message,'warning'); return; }
const datos = {
    pagos: pagos,
    cajaSesionId: document.getElementById("cajaActiva")?.value || null,
    vendedorId: document.getElementById("ventaVendedor")?.value || null,
    documentoCliente: documento,
    nombreCliente: nombre,
    sinCliente: sinCliente,
    serieComprobanteId: serieId,
    formaPago: formaPago,
    metodoPago: metodoPago,
    montoRecibido: montoRecibido,
    productos: productosAgregados.map(p => ({
        id: p.id,
        cantidad: p.cantidad,
        precio: p.precio
    })),
    total: total,
    tipoDescuento: document.getElementById('tipoDescuento').value,
    valorDescuento: Number(document.getElementById('valorDescuento').value || 0),
    codigoCupon: document.getElementById('codigoCupon')?.value?.trim() || null,
    claveDescuento: claveDescuentoAutorizada

    ,nota: document.getElementById('notaVenta').value
    ,cotizacionId: document.getElementById('cotizacionId').value || null
};

try {
    const response = await fetch('/ventas/guardar', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(datos)
    });
    const result = await response.json();

    if (result.status === 'success') {
        sessionStorage.removeItem('venta-paso');
        Swal.fire({
            title: '¡Venta registrada!',
            text: `Número de comprobante: ${result.numeroDocumento}`,
            icon: 'success',
            confirmButtonColor: '#2e7d32',
            timer: 2000
        }).then(() => {
            if (document.body.dataset.pasoPago === 'true') { location.href = '/ventas/nueva'; return; }
            modalNuevaVenta.hide();
            if (document.getElementById('modalNuevaVenta').classList.contains('pos-inline')) {
                resetearFormularioNuevaVenta();
                window.actualizarVendedorCaja?.();
                document.querySelector('.pos-checkout').open = false;
                cargarProductos();
            } else filtrarVentas();
        });
    } else {
        Swal.fire('Error', result.message || 'Error al guardar la venta', 'error');
        if (btnGuardarVenta) {
            btnGuardarVenta.disabled = false;
            btnGuardarVenta.innerHTML = '<i class="bi bi-check-circle me-1"></i> Guardar Venta';
        }
    }
} catch (error) {
    Swal.fire('Error', 'Error al conectar con el servidor', 'error');
    if (btnGuardarVenta) {
        btnGuardarVenta.disabled = false;
        btnGuardarVenta.innerHTML = '<i class="bi bi-check-circle me-1"></i> Guardar Venta';
    }
}
}

// ========== FILTROS ==========
function filtrarVentas() {
const desde = document.getElementById('filtroDesde').value;
const hasta = document.getElementById('filtroHasta').value;
let url = '/ventas/listar';
const params = [];
if (desde) params.push(`desde=${desde}`);
if (hasta) params.push(`hasta=${hasta}`);
if (params.length > 0) url += '?' + params.join('&');
window.location.href = url;
}

function limpiarFiltros() {
window.location.href = '/ventas/listar';
}

// ========== VER DETALLE ==========
async function verDetalleVenta(id) {
ventaIdSeleccionada = id;
ventaDetalleSeleccionada = null;
document.getElementById('btnVerPDFDetalle').style.display = 'none';
document.getElementById('btnEnviarWhatsappDetalle').style.display = 'none';
document.getElementById('btnEnviarCorreoDetalle').style.display = 'none';
document.getElementById('detalleVentaContent').innerHTML = `
    <div class="text-center py-4">
        <div class="spinner-border text-success" role="status"></div>
        <p class="mt-2">Cargando detalles...</p>
    </div>
`;
modalDetalle.show();

try {
    const response = await fetch(`/ventas/detalle/${id}`);
    const data = await response.json();
    if (data.status !== 'success') {
        throw new Error(data.message || 'No se pudo cargar el detalle');
    }
    ventaDetalleSeleccionada = data;

    let html = `
        <div class="row g-3 mb-3">
            <div class="col-md-6">
                <div class="app-info-tile">
                    <small class="text-muted text-uppercase">N° Documento</small>
                    <h5 class="fw-bold mb-0 font-monospace">${data.venta.numeroDocumento || 'N/A'}</h5>
                </div>
            </div>
            <div class="col-md-6">
                <div class="app-info-tile">
                    <small class="text-muted text-uppercase">Fecha y Hora</small>
                    <h5 class="fw-bold mb-0">${data.venta.fecha || ''} ${data.venta.hora || ''}</h5>
                </div>
            </div>
        </div>
        <div class="row g-3 mb-3">
            <div class="col-md-7">
                <div class="app-info-tile">
                    <small class="text-muted text-uppercase">Cliente</small>
                    <h6 class="fw-bold mb-0 client-full-name">${escapeHtml(data.venta.nombreCliente) || 'CLIENTE GENERAL'}</h6>
                    <small class="text-muted">DNI/RUC: ${data.venta.documentoCliente || '-'}</small>
                </div>
            </div>
            <div class="col-md-5">
                <div class="app-info-tile">
                    <small class="text-muted text-uppercase">Vendedor</small>
                    <h6 class="fw-bold mb-0">${data.venta.usuario?.nombre || 'Sistema'}</h6>
                    ${(data.venta.pagos || []).map(p => `<small class="d-block">${escapeHtml(p.metodo)}: S/ ${Number(p.monto).toFixed(2)} ${p.referencia ? '(' + escapeHtml(p.referencia) + ')' : ''}</small>`).join('')}
                    <small class="text-muted">Forma: ${data.venta.formaPago || 'CONTADO'} | Método: ${data.venta.metodoPago || data.credito?.metodoPagoInicial || '-'}</small>
                    ${(data.venta.metodoPago === 'EFECTIVO' || data.venta.metodoPago === 'MIXTO') && data.venta.montoRecibido != null ? `<small class="d-block text-muted">Recibido: S/ ${data.venta.montoRecibido.toFixed(2)} | Vuelto: S/ ${(data.venta.vuelto || 0).toFixed(2)}</small>` : ''}
                </div>
            </div>
        </div>
        ${data.venta.nota ? `<div class="alert alert-light border rounded-0"><strong>Observaciones:</strong> ${escapeHtml(data.venta.nota)}</div>` : ''}
        <div class="app-section mb-0">
        <div class="app-section-title"><i class="bi bi-box-seam"></i>Productos</div>
        <div class="table-responsive modal-table-wrap">
            <table class="table table-sm table-bordered">
                <thead class="table-light">
                    <tr>
                        <th>Producto</th>
                        <th class="text-center">Cant.</th>
                        <th class="text-end">Precio Unit.</th>
                        <th class="text-end">Subtotal</th>
                    </tr>
                </thead>
                <tbody>
    `;
    
    if (data.detalles && data.detalles.length > 0) {
        data.detalles.forEach(d => {
            html += `<tr>
                <td>${escapeHtml(d.nombreProducto || d.producto?.nombre) || 'Producto'}</td>
                <td class="text-center">${d.cantidad}</td>
                <td class="text-end">S/ ${(d.precioUnitario || 0).toFixed(2)}</td>
                <td class="text-end fw-bold">S/ ${(d.subtotal || 0).toFixed(2)}</td>
            </tr>`;
        });
    } else {
        html += `<tr><td colspan="4" class="text-center">No hay productos registrados</td></tr>`;
    }
    
    if ((data.venta.descuento || 0) > 0) {
        html += `<tr>
            <td colspan="3" class="text-end fw-bold">Subtotal:</td>
            <td class="text-end">S/ ${(data.venta.subtotal || data.venta.total || 0).toFixed(2)}</td>
        </tr><tr>
            <td colspan="3" class="text-end fw-bold text-danger">Descuento:</td>
            <td class="text-end fw-bold text-danger">- S/ ${(data.venta.descuento || 0).toFixed(2)}</td>
        </tr>`;
    }

    html += `
                </tbody>
                <tfoot class="table-light">
                    <tr>
                        <td colspan="3" class="text-end fw-bold">TOTAL:</td>
                        <td class="text-end fw-bold text-success fs-6">S/ ${(data.venta.total || 0).toFixed(2)}</td>
                    </tr>
    `;
    
    if (data.venta.formaPago === 'CREDITO') {
        if (data.credito && data.credito.pagoInicial > 0) {
            html += `<tr>
                <td colspan="3" class="text-end fw-bold">Pago Inicial:</td>
                <td class="text-end fw-bold text-info">S/ ${(data.credito.pagoInicial || 0).toFixed(2)} (${data.credito.metodoPagoInicial || '-'})</td>
            </tr>`;
        }
        html += `<tr>
            <td colspan="3" class="text-end fw-bold">Deuda Restante:</td>
            <td class="text-end fw-bold text-danger">S/ ${(data.venta.deuda || 0).toFixed(2)}</td>
        </tr>`;
    }
    
    html += `
                </tfoot>
            </table>
        </div>
    `;

    if (data.venta.formaPago === 'CREDITO') {
        html += `
            <div class="mt-4">
                <h6 class="fw-bold mb-3">
                    <i class="bi bi-calendar-check me-2"></i>Historial de cuotas y pagos
                </h6>
                <div class="table-responsive">
                    <table class="table table-sm table-bordered align-middle mb-0">
                        <thead class="table-light">
                            <tr>
                                <th>Cuota</th>
                                <th>Vencimiento</th>
                                <th class="text-end">Monto</th>
                                <th>Estado</th>
                                <th>Fecha de pago</th>
                                <th>Medio de pago</th>
                            </tr>
                        </thead>
                        <tbody>
        `;

        if (data.cuotas && data.cuotas.length > 0) {
            data.cuotas.forEach(cuota => {
                const estado = String(cuota.estado || 'PENDIENTE').toUpperCase();
                const claseEstado = estado === 'PAGADO'
                    ? 'bg-success'
                    : estado === 'VENCIDO' ? 'bg-danger' : 'bg-warning text-dark';
                const fechaPago = cuota.fechaPago
                    ? String(cuota.fechaPago).replace('T', ' ').substring(0, 16)
                    : '-';

                html += `
                    <tr>
                        <td>${cuota.numeroCuota}</td>
                        <td>${cuota.fechaVencimiento || '-'}</td>
                        <td class="text-end">S/ ${Number(cuota.monto || 0).toFixed(2)}</td>
                        <td><span class="badge ${claseEstado}">${estado}</span></td>
                        <td>${fechaPago}</td>
                        <td>${cuota.medioPago || '-'}</td>
                    </tr>
                `;
            });
        } else {
            html += `
                <tr>
                    <td colspan="6" class="text-center text-muted py-3">
                        Aún no hay cuotas registradas para esta venta.
                    </td>
                </tr>
            `;
        }

        html += `
                        </tbody>
                    </table>
                </div>
            </div>
        `;
    }
    
    document.getElementById('detalleVentaContent').innerHTML = html;
    document.getElementById('btnVerPDFDetalle').style.display = 'inline-block';
    document.getElementById('btnEnviarWhatsappDetalle').style.display = 'inline-block';
    document.getElementById('btnEnviarCorreoDetalle').style.display = 'inline-block';
    
    
} catch (error) {
    document.getElementById('detalleVentaContent').innerHTML = `
        <div class="alert alert-danger text-center">
            <i class="bi bi-exclamation-triangle-fill me-2"></i>
            Error al cargar los detalles de la venta
        </div>
        </div>
    `;
    document.getElementById('btnVerPDFDetalle').style.display = 'none';
    document.getElementById('btnEnviarWhatsappDetalle').style.display = 'none';
}
}

// ========== EDITAR VENTA ==========
function editarVenta(id) {
// Redirigir a la página de edición
window.location.href = `/ventas/editar/${id}`;
}

function verPDFDesdeModal() {
if (ventaIdSeleccionada) {
    const ticket = document.getElementById('formatoPDFDetalle')?.value === 'ticket';
    window.open(`/ventas/ticket/${ventaIdSeleccionada}?ticket=${ticket}`, '_blank', 'noopener,width=800,height=600');
}
}

async function enviarCorreoDesdeModal() {
if (!ventaIdSeleccionada) {
    Swal.fire('Venta no seleccionada', 'Abre nuevamente el detalle de la venta.', 'warning');
    return;
}
const {value: correo} = await Swal.fire({
    title: 'Enviar comprobante',
    input: 'email',
    inputLabel: 'Correo de destino',
    inputValue: ventaDetalleSeleccionada?.venta?.correoCliente || '',
    inputPlaceholder: 'cliente@correo.com',
    showCancelButton: true,
    confirmButtonText: 'Enviar',
    cancelButtonText: 'Cancelar',
    inputValidator: value => {
        if (!value) return 'Ingresa un correo de destino';
    }
});
if (!correo) return;
const boton = document.getElementById('btnEnviarCorreoDetalle');
const contenidoOriginal = boton.innerHTML;
boton.disabled = true;
boton.innerHTML = '<span class="spinner-border spinner-border-sm me-1"></span> Enviando...';
try {
    Swal.fire({title:'Enviando comprobante...',text:'Espera mientras confirmamos el envio.',allowOutsideClick:false,allowEscapeKey:false,showConfirmButton:false,didOpen:()=>Swal.showLoading()});
    const response = await fetch(`/ventas/enviar-comprobante/${ventaIdSeleccionada}`, {
        method: 'POST',
        headers: {'Content-Type': 'application/json'},
        body: JSON.stringify({correo: correo.trim()})
    });
    const result = await response.json();
    if (!response.ok || result.status !== 'success') {
        throw new Error(result.message || 'No se pudo enviar el comprobante');
    }
    Swal.fire('Enviado', `El comprobante fue enviado a ${correo.trim()}.`, 'success');
} catch (error) {
    Swal.fire('No se pudo enviar', error.message || 'Verifica la configuración de correo.', 'error');
} finally {
    boton.disabled = false;
    boton.innerHTML = contenidoOriginal;
}
}

async function enviarWhatsAppDesdeModal() {
if (!ventaDetalleSeleccionada || !ventaDetalleSeleccionada.venta) return;

const venta = ventaDetalleSeleccionada.venta;
const {value: numero} = await Swal.fire({
    title: 'Enviar por WhatsApp',
    input: 'tel',
    inputLabel: 'Número de destino',
    inputValue: venta.celularCliente || '',
    inputPlaceholder: 'Ej: 987654321',
    showCancelButton: true,
    confirmButtonText: 'Abrir WhatsApp',
    cancelButtonText: 'Cancelar',
    inputValidator: value => {
        const limpio = String(value || '').replace(/\D/g, '');
        if (!limpio) return 'Ingresa el número de WhatsApp';
        if (limpio.length < 9 || limpio.length > 15) return 'Ingresa un número válido';
    }
});
if (!numero) return;
const detalles = ventaDetalleSeleccionada.detalles || [];
const lineasProductos = detalles.map(d => {
    const nombre = d.nombreProducto || d.producto?.nombre || 'Producto';
    const cantidad = d.cantidad || 0;
    const subtotal = Number(d.subtotal || 0).toFixed(2);
    return `- ${nombre} x${cantidad}: S/ ${subtotal}`;
}).join('\n');

const mensaje = [
    `Comprobante: ${venta.numeroDocumento || '-'}`,
    `Cliente: ${venta.nombreCliente || 'CLIENTE GENERAL'}`,
    `Fecha: ${venta.fecha || ''} ${venta.hora || ''}`.trim(),
    `Forma de pago: ${venta.formaPago || 'CONTADO'}`,
    '',
    'Productos:',
    lineasProductos || '- Sin productos',
    '',
    `Total: S/ ${Number(venta.total || 0).toFixed(2)}`,
    `PDF: ${window.location.origin}/ventas/ticket/${venta.id}`
].join('\n');

let numeroDestino = String(numero).replace(/\D/g, '');
if (numeroDestino.length === 9) numeroDestino = `51${numeroDestino}`;
window.open(`https://wa.me/${numeroDestino}?text=${encodeURIComponent(mensaje)}`, '_blank');
}

// ========== GESTIONAR CUOTAS ==========



function escapeHtml(text) {
if (!text) return '';
const div = document.createElement('div');
div.textContent = text;
return div.innerHTML;
}

function renderTarjetasProductos() {
 const q = (document.getElementById('buscarProductoPos')?.value || '').trim().toLowerCase();
 const cajaAbierta = Boolean(document.getElementById('cajaActiva')?.value);
 const aviso = document.getElementById('posAvisoCaja');
 if (aviso) aviso.hidden = cajaAbierta;
 const lista = productosDisponibles.filter(p => `${p.nombre} ${p.marca || ''} ${p.categoria || ''} ${p.codigoBarras || ''}`.toLowerCase().includes(q));
 const contador = document.getElementById('posResultados');
 if (contador) contador.textContent = `${lista.length} producto${lista.length === 1 ? '' : 's'}`;
 document.getElementById('tarjetasProductos').innerHTML = lista.map(p => {
   const disponible = Number(p.stock) > 0;
   const estado = !cajaAbierta && Number(p.stock) > 0 ? `${Number(p.stock)} disponibles · caja pendiente` : Number(p.stock) > 0 ? `${Number(p.stock)} disponibles` : 'Sin stock disponible';
   return `<button type="button" class="pos-tarjeta" data-producto-pos="${p.id}" ${disponible ? '' : 'disabled'} aria-label="${escapeHtml(p.nombre)}. ${escapeHtml(estado)}"><img src="${escapeHtml(p.imagen || '/imagenes/productos/default.png')}" alt=""><strong>${escapeHtml(p.nombre)}</strong>${p.marca ? `<small>${escapeHtml(p.marca)}</small>` : ''}<b>S/ ${Number(p.precioPromocional ?? p.precio).toFixed(2)}</b>${p.ofertaCantidad && p.ofertaPrecio ? `<small class="text-success">${p.ofertaCantidad} por S/ ${Number(p.ofertaPrecio).toFixed(2)}</small>` : ''}<span class="pos-product-state"><span>${estado}</span>${disponible ? '<i class="bi bi-plus" aria-hidden="true"></i>' : ''}</span></button>`;
 }).join('') || '<div class="pos-cart-empty"><i class="bi bi-search" aria-hidden="true"></i><strong>No se encontraron productos</strong><span>Prueba con otro nombre, marca o código.</span></div>';
}
function agregarTarjeta(id) {
 document.getElementById('productoSelect').value = String(id);
 document.getElementById('cantidadProducto').value = '1';
 agregarProducto();
}
document.addEventListener('DOMContentLoaded', () => {
 document.getElementById('buscarProductoPos').addEventListener('input', renderTarjetasProductos);
 document.getElementById('activarLector').addEventListener('click', () => document.getElementById('lectorBarras').focus());
 document.getElementById('tarjetasProductos').addEventListener('click', e => {const b=e.target.closest('[data-producto-pos]');if(b)agregarTarjeta(b.dataset.productoPos);});
 document.getElementById('lectorBarras').addEventListener('keydown', e => {
  if(e.key !== 'Enter')return; e.preventDefault();
  const codigo=e.target.value.trim(); if(!codigo)return;
  const encontrados=productosDisponibles.filter(p => p.codigoBarras === codigo);
  if(encontrados.length === 1) { agregarTarjeta(encontrados[0].id); document.getElementById('lectorMensaje').textContent='Código leído: '+encontrados[0].nombre; }
  else document.getElementById('lectorMensaje').textContent=encontrados.length ? 'Código duplicado. Revise los productos.' : 'Código no registrado: '+codigo;
  e.target.value=''; e.target.focus();
 });
});

let cajaVentaActual = '';
document.addEventListener('caja-actualizada', async () => {
    if (!document.getElementById('modalNuevaVenta')?.classList.contains('pos-inline')) return;
    const cajaId = document.getElementById('cajaActiva').value;
    if (cajaVentaActual && cajaVentaActual !== cajaId) {
        resetearFormularioNuevaVenta();
        await window.actualizarVendedorCaja?.();
    }
    cajaVentaActual = cajaId;
    await restaurarPasoVenta();
    const configuracion = document.getElementById('configurarCaja');
    if (configuracion) configuracion.open = !cajaId;
    await cargarProductos();
    const cotizacionId = document.getElementById('cotizacionId').value;
    if (cajaId && cotizacionId) await cargarCotizacionEnVenta(cotizacionId);
});
function confirmarCambioCajaVenta() {
    return !productosAgregados.length || confirm('Al cambiar o cerrar la caja se vaciará la venta en curso. ¿Continuar?');
}

let borradorRestaurado = false;
const camposPasoVenta = ['ventaVendedor', 'tipoDescuento', 'valorDescuento', 'codigoCupon',
 'clienteDocumento', 'nombreCliente', 'sinCliente', 'notaVenta', 'cotizacionId'];
function guardarPasoVenta() {
 const campos = Object.fromEntries(camposPasoVenta.map(id => [id, document.getElementById(id)?.value || '']));
 sessionStorage.setItem('venta-paso', JSON.stringify({productos: productosAgregados, campos,
 caja: document.getElementById('cajaActiva').value}));
}
async function restaurarPasoVenta() {
 if (borradorRestaurado) return;
 borradorRestaurado = true;
 let draft;
 try { draft = JSON.parse(sessionStorage.getItem('venta-paso') || 'null'); } catch { sessionStorage.removeItem('venta-paso'); }
 if (!draft) {
  if (document.body.dataset.pasoPago === 'true') location.replace('/ventas/nueva');
  return;
 }
 const caja = document.getElementById('cajaActiva');
 if (draft.caja && [...caja.options].some(o => o.value === draft.caja)) {
  caja.value = draft.caja;
  cajaVentaActual = draft.caja;
  await window.actualizarVendedorCaja?.();
 } else if (draft.caja) {
  sessionStorage.removeItem('venta-paso');
  await Swal.fire('Caja no disponible', 'Selecciona una caja abierta para continuar.', 'warning');
  location.replace('/ventas/nueva'); return;
 }
 productosAgregados = draft.productos || [];
 sincronizarPreciosCarrito();
 Object.entries(draft.campos || {}).forEach(([id,value]) => {
  if (id === 'serieComprobante') return;
  const input = document.getElementById(id); if (input) input.value = value;
 });
 actualizarTablaProductos();
 actualizarTotal();
}
document.addEventListener('DOMContentLoaded', () => {
 document.getElementById('continuarVentaPagina')?.addEventListener('click', async event => {
  if (!productosAgregados.length) { Swal.fire('Agrega productos', 'Selecciona al menos un producto.', 'info'); return; }
  if (!document.getElementById('cajaActiva').value) { Swal.fire('Abre una caja', 'Selecciona una caja antes de continuar.', 'info'); return; }
  const button = event.currentTarget;
  if (button.disabled) return;
  button.disabled = true;
  try {
   if (!await cargarProductos()) { Swal.fire('No se pudo actualizar el importe', 'Vuelve a intentar para cargar los precios vigentes.', 'error'); return; }
   guardarPasoVenta(); location.href = '/ventas/pago';
  } finally { button.disabled = false; }
 });
 document.getElementById('volverProductos')?.addEventListener('click', guardarPasoVenta);
});

document.addEventListener('DOMContentLoaded', () => {
 if (document.body.dataset.pasoPago !== 'true') return;
 const layout = document.querySelector('.pos-layout');
 const carrito = layout.querySelector('.pos-carrito');
 const checkout = carrito.querySelector('.pos-checkout');
 const volver = document.getElementById('volverProductos');
 checkout.open = true;
 layout.insertBefore(checkout, carrito);
 const footer = checkout.querySelector('.modal-footer');
 footer.classList.add('pago-confirmacion');
 carrito.append(footer);
 const boton = document.getElementById('btnGuardarVenta');
 boton.innerHTML = '<i class="bi bi-check-circle me-2"></i>Confirmar y registrar venta';
 if (volver) document.querySelector('.pos-page-heading').prepend(volver);
 const titulo = carrito.querySelector('h3');
 if (titulo) titulo.innerHTML = '<i class="bi bi-receipt me-2"></i>Resumen de venta';
});
