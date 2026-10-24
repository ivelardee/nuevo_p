const inventarioApiBase = document.body.dataset.inventarioApiBase || '/inventario/api/';
let movimientosActuales = [];
let productoActual = '';
let productoActualId = null;
const modalAjuste = new bootstrap.Modal(document.getElementById('modalAjuste'));

function texto(value) {
    const div = document.createElement('div');
    div.textContent = value ?? '';
    return div.innerHTML;
}

function etiquetaMotivo(motivo) {
    return {
        COMPRA: 'Compra',
        VENTA: 'Venta',
        DEVOLUCION_CLIENTE: 'Devolucion de cliente',
        AJUSTE_ENTRADA: 'Ajuste de entrada',
        DANIO: 'Producto dañado',
        AJUSTE_SALIDA: 'Ajuste de salida'
    }[motivo] || motivo || '-';
}

document.getElementById('inventorySearch')?.addEventListener('input', event => {
    const query = event.target.value.trim().toLowerCase();
    document.querySelectorAll('#inventoryBody tr[data-name]').forEach(row => {
        const text = `${row.dataset.name || ''} ${row.dataset.category || ''}`;
        row.classList.toggle('d-none', query && !text.includes(query));
    });
});

document.querySelectorAll('.btn-movimientos').forEach(button => {
    button.addEventListener('click', () => abrirMovimientos(button));
});
document.querySelectorAll('.btn-ajuste').forEach(button => {
    button.addEventListener('click', () => abrirAjuste(button));
});

document.getElementById('btnExportarMovimientos')?.addEventListener('click', exportarMovimientosExcel);
document.getElementById('formAjuste')?.addEventListener('submit', registrarAjuste);

async function abrirAjuste(button) {
    const tipo = button.dataset.tipo;
    document.getElementById('ingresoLoteCampos').hidden = tipo !== 'ENTRADA';
    for(const id of ['ajusteLote','ajusteVencimiento']) {document.getElementById(id).required=tipo==='ENTRADA';document.getElementById(id).disabled=tipo!=='ENTRADA';}
    const productoId = button.dataset.id;
    document.getElementById('formAjuste').reset();
    document.getElementById('ajusteProductoId').value = productoId;
    document.getElementById('ajusteTipo').value = tipo;
    document.getElementById('ajusteProductoNombre').textContent = button.dataset.name || 'Producto';
    document.getElementById('ajusteTitulo').textContent = tipo === 'ENTRADA' ? 'Registrar entrada de stock' : 'Registrar salida de stock';
    const contexto = document.getElementById('ajusteContexto');
    const tipoBadge = document.getElementById('ajusteTipoBadge');
    const guardarButton = document.getElementById('btnGuardarAjuste');
    const icono = document.getElementById('ajusteIcono');
    contexto.classList.toggle('salida', tipo === 'SALIDA');
    tipoBadge.className = `badge px-3 py-2 ${tipo === 'ENTRADA' ? 'bg-success' : 'bg-danger'}`;
    tipoBadge.textContent = tipo === 'ENTRADA' ? 'Entrada de stock' : 'Salida de stock';
    guardarButton.className = `btn px-4 ${tipo === 'ENTRADA' ? 'btn-success' : 'btn-danger'}`;
    guardarButton.innerHTML = `<i class="bi bi-check2-circle me-1"></i> Registrar ${tipo === 'ENTRADA' ? 'entrada' : 'salida'}`;
    icono.innerHTML = tipo === 'ENTRADA'
        ? '<i class="bi bi-box-arrow-in-down"></i>'
        : '<i class="bi bi-box-arrow-up"></i>';
    document.getElementById('ajusteMotivo').innerHTML = tipo === 'ENTRADA'
        ? '<option value="DEVOLUCION_CLIENTE">Devolucion de cliente</option><option value="AJUSTE_ENTRADA">Ajuste de entrada</option>'
        : '<option value="DANIO">Producto dañado</option><option value="AJUSTE_SALIDA">Ajuste de salida</option>';
    document.getElementById('ajusteError').classList.add('d-none');
    modalAjuste.show();
}

async function registrarAjuste(event) {
    event.preventDefault();
    const button = document.getElementById('btnGuardarAjuste');
    const errorBox = document.getElementById('ajusteError');
    button.disabled = true;
    errorBox.classList.add('d-none');
    try {
        const response = await fetch(`${inventarioApiBase}movimientos`, {
            method: 'POST',
            body: new URLSearchParams(new FormData(event.target))
        });
        if (!response.ok) throw new Error(await response.text());
        modalAjuste.hide();
        window.location.reload();
    } catch (error) {
        errorBox.textContent = error.message || 'No se pudo registrar el movimiento.';
        errorBox.classList.remove('d-none');
    } finally {
        button.disabled = false;
    }
}

async function abrirMovimientos(button) {
    productoActualId = button.dataset.id;
    productoActual = button.dataset.name || 'Producto';
    document.getElementById('movProducto').textContent = productoActual;
    document.getElementById('movimientosBody').innerHTML = '<tr><td colspan="7" class="text-center text-muted py-4">Cargando movimientos...</td></tr>';
    actualizarResumen([]);

    try {
        const response = await fetch(`${inventarioApiBase}productos/${button.dataset.id}/movimientos`, {
            headers: { 'Accept': 'application/json' }
        });
        if (!response.ok) {
            const message = await response.text();
            throw new Error(message || 'No se pudieron cargar los movimientos.');
        }
        movimientosActuales = await response.json();
        actualizarResumen(movimientosActuales);
        renderMovimientos(movimientosActuales);
    } catch (error) {
        document.getElementById('movimientosBody').innerHTML = `<tr><td colspan="7" class="text-center text-danger py-4">${texto(error.message)}</td></tr>`;
    }
}

function renderMovimientos(movimientos) {
    if (!movimientos.length) {
        document.getElementById('movimientosBody').innerHTML = '<tr><td colspan="7" class="text-center text-muted py-4">Este producto aun no registra ajustes de inventario.</td></tr>';
        return;
    }
    document.getElementById('movimientosBody').innerHTML = movimientos.map(mov => `
        <tr>
            <td>${texto(String(mov.fecha || '').replace('T', ' '))}</td>
            <td><span class="badge movement-type-badge ${mov.tipo === 'ENTRADA' ? 'bg-success' : 'bg-danger'}">${texto(mov.tipo)}</span></td>
            <td class="movement-reason">${texto(etiquetaMotivo(mov.motivo))}</td>
            <td class="text-center fw-bold">${mov.cantidad || 0}</td>
            <td class="text-center stock-change">${mov.stockAnterior || 0} &rarr; ${mov.stockPosterior || 0}</td>
            <td>${texto(mov.usuario || '-')}</td>
            <td class="movement-observation">${texto(mov.observacion || '-')}</td>
        </tr>
    `).join('');
}

function actualizarResumen(movimientos) {
    document.getElementById('movTotalRegistros').textContent = movimientos.length;
    document.getElementById('movTotalEntradas').textContent =
        movimientos.filter(mov => mov.tipo === 'ENTRADA').reduce((total, mov) => total + Number(mov.cantidad || 0), 0);
    document.getElementById('movTotalSalidas').textContent =
        movimientos.filter(mov => mov.tipo === 'SALIDA').reduce((total, mov) => total + Number(mov.cantidad || 0), 0);
}

function exportarMovimientosExcel() {
    if(productoActualId) window.location.href=`/inventario/api/productos/${encodeURIComponent(productoActualId)}/excel`;
}
