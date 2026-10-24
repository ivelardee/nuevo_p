document.addEventListener('DOMContentLoaded', () => {
    // Oculta duplicados históricos aunque el servidor todavía tenga registros
    // antiguos con el mismo nombre escrito en mayúsculas/minúsculas distintas.
    const clave = valor => String(valor || '').normalize('NFD').replace(/[\u0300-\u036f]/g, '')
        .toUpperCase().replace(/[^A-Z0-9]+/g, ' ').trim().replace(/^STAND 0+([0-9]+)$/, 'STAND $1');
    const nombres = new Set();
    document.querySelectorAll('#ubicacionesTab tbody tr').forEach(row => {
        const nombre = row.querySelector('td:nth-child(2)')?.textContent;
        const tipo = row.querySelector('td:nth-child(3)')?.textContent;
        const key = clave(tipo) + ':' + clave(nombre);
        if (!key || row.querySelector('td[colspan]')) return;
        if (nombres.has(key)) row.hidden = true;
        else nombres.add(key);
    });
    document.querySelectorAll('select[onchange] option').forEach(option => {
        const key = clave(option.textContent.replace(/^(ALMACÉN|SUCURSAL)\s*[·-]\s*/i, ''));
        if (!key || option.value === '') return;
        const select = option.parentElement;
        const seen = select.dataset.ubicacionesVistas ? JSON.parse(select.dataset.ubicacionesVistas) : [];
        if (seen.includes(key)) option.remove();
        else { seen.push(key); select.dataset.ubicacionesVistas = JSON.stringify(seen); }
    });
    const modalSucursalElement = document.getElementById('modalSucursal');
    const modalSucursal = modalSucursalElement ? new bootstrap.Modal(modalSucursalElement) : null;
    document.querySelectorAll('.btn-editar-ubicacion').forEach(button => button.addEventListener('click', () => {
        document.getElementById('sucursalId').value = button.dataset.id || '';
        document.getElementById('sucursalCodigo').value = button.dataset.codigo || '';
        document.getElementById('sucursalNombre').value = button.dataset.nombre || '';
        document.getElementById('sucursalDireccion').value = button.dataset.direccion || '';
        document.getElementById('sucursalTelefono').value = button.dataset.telefono || '';
        document.getElementById('sucursalActivo').value = button.dataset.activo || 'true';
        document.getElementById('sucursalTipo').value = button.dataset.tipo || 'SUCURSAL';
        document.getElementById('tituloModalSucursal').textContent = button.dataset.tipo === 'ALMACEN_GENERAL' ? 'Editar almacén general' : (button.dataset.tipo === 'ALMACEN' ? 'Editar almacén' : 'Editar sucursal');
        document.getElementById('btnGuardarSucursal').textContent = 'Guardar cambios';
        document.getElementById('avisoAlmacenGeneral').classList.toggle('d-none', button.dataset.tipo !== 'ALMACEN_GENERAL');
        modalSucursal.show();
    }));
    modalSucursalElement?.addEventListener('hidden.bs.modal', () => {
        document.getElementById('formSucursal').reset();
        document.getElementById('sucursalId').value = '';
        document.getElementById('sucursalTipo').value = 'SUCURSAL';
        document.getElementById('sucursalActivo').value = 'true';
        document.getElementById('tituloModalSucursal').textContent = 'Registrar sucursal';
        document.getElementById('btnGuardarSucursal').textContent = 'Guardar sucursal';
        document.getElementById('avisoAlmacenGeneral').classList.add('d-none');
    });

    const modalElement = document.getElementById('modalAjusteUbicacion');
    const form = document.getElementById('formAjusteUbicacion');
    if (!modalElement || !form) return;
    const modal = new bootstrap.Modal(modalElement);

    document.querySelectorAll('.btn-ajuste-ubicacion').forEach(button => button.addEventListener('click', () => {
        const tipo = button.dataset.tipo;
        document.getElementById('ubicacionLoteCampos').hidden=tipo!=='ENTRADA';
        for(const id of ['ubicacionLote','ubicacionVencimiento']){document.getElementById(id).required=tipo==='ENTRADA';document.getElementById(id).disabled=tipo!=='ENTRADA';}
        form.reset();
        document.getElementById('ajusteUbicacionProductoId').value = button.dataset.productoId;
        document.getElementById('ajusteUbicacionTipo').value = tipo;
        document.getElementById('ajusteUbicacionProductoNombre').textContent = button.dataset.productoNombre;
        document.getElementById('ajusteUbicacionTitulo').textContent = tipo === 'ENTRADA' ? 'Registrar entrada de stock' : 'Registrar salida de stock';
        document.getElementById('ajusteUbicacionBadge').className = `badge px-3 py-2 ${tipo === 'ENTRADA' ? 'bg-success' : 'bg-danger'}`;
        document.getElementById('ajusteUbicacionBadge').textContent = tipo === 'ENTRADA' ? 'Entrada de stock' : 'Salida de stock';
        document.getElementById('ajusteUbicacionIcono').innerHTML = tipo === 'ENTRADA' ? '<i class="bi bi-box-arrow-in-down"></i>' : '<i class="bi bi-box-arrow-up"></i>';
        document.getElementById('ajusteUbicacionMotivo').innerHTML = tipo === 'ENTRADA'
            ? '<option value="DEVOLUCION_CLIENTE">Devolución de cliente</option><option value="AJUSTE_ENTRADA">Ajuste de entrada</option>'
            : '<option value="DANIO">Producto dañado</option><option value="AJUSTE_SALIDA">Ajuste de salida</option>';
        const save = document.getElementById('btnGuardarAjusteUbicacion');
        save.className = `btn ${tipo === 'ENTRADA' ? 'btn-success' : 'btn-danger'}`;
        save.innerHTML = `<i class="bi bi-check2-circle me-1"></i>Registrar ${tipo === 'ENTRADA' ? 'entrada' : 'salida'}`;
        document.getElementById('ajusteUbicacionError').classList.add('d-none');
        modal.show();
    }));

    form.addEventListener('submit', async event => {
        event.preventDefault();
        const error = document.getElementById('ajusteUbicacionError');
        const save = document.getElementById('btnGuardarAjusteUbicacion');
        error.classList.add('d-none'); save.disabled = true;
        try {
            const response = await fetch('/inventario/api/movimientos', { method: 'POST', body: new URLSearchParams(new FormData(form)) });
            if (!response.ok) throw new Error(await response.text());
            window.location.reload();
        } catch (exception) {
            error.textContent = exception.message || 'No se pudo registrar el movimiento.';
            error.classList.remove('d-none'); save.disabled = false;
        }
    });
});
