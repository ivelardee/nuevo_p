const instModalProducto = new bootstrap.Modal(document.getElementById('modalProducto'));
let archivosProductoSeleccionados = [];
let indiceImagenArrastrada = null;

function escaparNombreArchivo(valor) {
    return String(valor || '').replace(/[&<>'"]/g, caracter => ({
        '&': '&amp;', '<': '&lt;', '>': '&gt;', "'": '&#39;', '"': '&quot;'
    })[caracter]);
}

function limpiarPreviewImagenesProducto() {
    archivosProductoSeleccionados = [];
    const preview = document.getElementById('productoImagenesPreview');
    preview?.querySelectorAll('img[data-object-url]').forEach(img => URL.revokeObjectURL(img.dataset.objectUrl));
    if (preview) { preview.innerHTML = ''; preview.classList.add('d-none'); }
    document.getElementById('productoImagenesOrdenAyuda')?.classList.add('d-none');
}

function sincronizarArchivosProducto() {
    const input = document.getElementById('productoImagenes');
    if (!input || typeof DataTransfer === 'undefined') return;
    const transferencia = new DataTransfer();
    archivosProductoSeleccionados.forEach(archivo => transferencia.items.add(archivo));
    input.files = transferencia.files;
}

function moverImagenProducto(origen, destino) {
    if (destino < 0 || destino >= archivosProductoSeleccionados.length || origen === destino) return;
    const [archivo] = archivosProductoSeleccionados.splice(origen, 1);
    archivosProductoSeleccionados.splice(destino, 0, archivo);
    sincronizarArchivosProducto();
    renderizarPreviewImagenesProducto();
}

function renderizarPreviewImagenesProducto() {
    const preview = document.getElementById('productoImagenesPreview');
    const ayuda = document.getElementById('productoImagenesOrdenAyuda');
    if (!preview) return;
    preview.querySelectorAll('img[data-object-url]').forEach(img => URL.revokeObjectURL(img.dataset.objectUrl));
    preview.innerHTML = '';
    if (!archivosProductoSeleccionados.length) {
        preview.classList.add('d-none'); ayuda?.classList.add('d-none'); return;
    }
    preview.classList.remove('d-none'); ayuda?.classList.remove('d-none');
    archivosProductoSeleccionados.forEach((archivo, indice) => {
        const item = document.createElement('div');
        item.className = 'product-image-preview'; item.draggable = true; item.dataset.index = indice;
        const url = URL.createObjectURL(archivo);
        const nombreSeguro = escaparNombreArchivo(archivo.name);
        item.innerHTML = `<img src="${url}" data-object-url="${url}" alt="Vista previa ${indice + 1}">
            <span class="product-image-preview-name" title="${nombreSeguro}">${nombreSeguro}</span>
            <div class="product-image-preview-order"><span>${indice === 0 ? 'Portada' : `Posición ${indice + 1}`}</span>
            <div class="product-image-preview-actions"><button type="button" data-move="left" ${indice === 0 ? 'disabled' : ''} title="Mover a la izquierda"><i class="bi bi-arrow-left"></i></button><button type="button" data-move="right" ${indice === archivosProductoSeleccionados.length - 1 ? 'disabled' : ''} title="Mover a la derecha"><i class="bi bi-arrow-right"></i></button></div></div>`;
        item.querySelector('[data-move="left"]')?.addEventListener('click', () => moverImagenProducto(indice, indice - 1));
        item.querySelector('[data-move="right"]')?.addEventListener('click', () => moverImagenProducto(indice, indice + 1));
        item.addEventListener('dragstart', () => { indiceImagenArrastrada = indice; item.classList.add('is-dragging'); });
        item.addEventListener('dragend', () => { indiceImagenArrastrada = null; item.classList.remove('is-dragging'); });
        item.addEventListener('dragover', event => event.preventDefault());
        item.addEventListener('drop', event => { event.preventDefault(); if (indiceImagenArrastrada !== null) moverImagenProducto(indiceImagenArrastrada, indice); });
        preview.appendChild(item);
    });
}

function prepararNuevoProducto() {
    limpiarPreviewImagenesProducto();
    document.getElementById('modalProductoTitulo').innerText = 'Registrar Producto';
    document.getElementById('modalProductoBoton').innerText = 'REGISTRAR EN ALMACÉN';
    document.getElementById('editProductoId').value = '';
    document.getElementById('editNombre').value = '';
    document.getElementById('editPrecio').value = '';
    document.getElementById('editCodigoBarras').value = '';
    document.getElementById('editOfertaCantidad').value = '';
    document.getElementById('editOfertaPrecio').value = '';
    document.getElementById('editUnidadMaster').value = '';
    document.getElementById('editMarca').value = '';
    document.getElementById('editUnidadMedida').value = '';
    document.getElementById('editCostoFicha').value = '';
    document.getElementById('editCategoria').value = '';
    document.getElementById('editProveedor').value = document.body.dataset.contextProviderId || '';
    document.getElementById('editDescripcion').value = '';
    document.getElementById('editStock').value = '0';
    document.getElementById('editStockMinimo').value = '10';
    document.getElementById('productoImagenes').value = '';
    document.getElementById('productoImagenes').required = true;
    document.getElementById('ayudaProductoImagenes').innerText = 'Selecciona una o mas imagenes para registrar el producto.';
    actualizarValidacionOferta();
    instModalProducto.show();
}

function editarProducto(btn) {
    const id = btn.getAttribute('data-id');
    
    fetch('/productos/api/' + id)
        .then(response => {
            if (!response.ok) throw new Error('Error al conectar con la API de productos');
            return response.json();
        })
        .then(producto => {
            limpiarPreviewImagenesProducto();
            document.getElementById('modalProductoTitulo').innerText = 'Editar Información del Producto';
            document.getElementById('modalProductoBoton').innerText = 'GUARDAR CAMBIOS';
            
            document.getElementById('editProductoId').value = producto.id;
            document.getElementById('editNombre').value = producto.nombre;
            document.getElementById('editPrecio').value = producto.precio;
            document.getElementById('editUnidadMaster').value = producto.unidadMaster ?? '';
            document.getElementById('editCodigoBarras').value = producto.codigoBarras || '';
            document.getElementById('editOfertaCantidad').value = producto.ofertaCantidad ?? '';
            document.getElementById('editOfertaPrecio').value = producto.ofertaPrecio ?? '';
            document.getElementById('editMarca').value = producto.marca || '';
            document.getElementById('editUnidadMedida').value = producto.unidadMedida || '';
            document.getElementById('editCostoFicha').value = producto.costoFicha ?? '';
            document.getElementById('editDescripcion').value = producto.descripcion || '';
            document.getElementById('editStock').value = producto.stock;
            document.getElementById('editStockMinimo').value = producto.stockMinimo || 10;
            document.getElementById('productoImagenes').value = '';
            document.getElementById('productoImagenes').required = false;
            document.getElementById('ayudaProductoImagenes').innerText = 'Opcional: si seleccionas imagenes nuevas, reemplazaran todas las imagenes actuales.';
            
            if (producto.categoria && producto.categoria.id) {
                document.getElementById('editCategoria').value = producto.categoria.id;
            } else {
                document.getElementById('editCategoria').value = '';
            }
            document.getElementById('editProveedor').value =
                producto.proveedor && producto.proveedor.id ? producto.proveedor.id : '';

            actualizarValidacionOferta();
    instModalProducto.show();
        })
        .catch(err => {
            Swal.fire({
                title: 'Error',
                text: 'No se pudieron obtener los datos del producto: ' + err.message,
                icon: 'error',
                confirmButtonText: 'Aceptar'
            });
        });
}

document.addEventListener('DOMContentLoaded', function() {
    document.getElementById('productoImagenes')?.addEventListener('change', event => {
        archivosProductoSeleccionados = Array.from(event.target.files || []);
        renderizarPreviewImagenesProducto();
    });
    const editProductoId = document.getElementById('editProductoId');
    if (editProductoId && editProductoId.value) {
        document.getElementById('modalProductoTitulo').innerText = 'Editar Información del Producto';
        document.getElementById('modalProductoBoton').innerText = 'GUARDAR CAMBIOS';
        actualizarValidacionOferta();
    instModalProducto.show();
    } else if (document.body.dataset.openNewProduct === 'true') {
        prepararNuevoProducto();
    }

    document.querySelectorAll('form[data-disable-on-submit]').forEach(form => {
        form.addEventListener('submit', () => {
            const submitBtn = form.querySelector('button[type="submit"]');
            if (!submitBtn) return;
            submitBtn.disabled = true;
            submitBtn.dataset.originalText = submitBtn.innerHTML;
            submitBtn.innerHTML = '<span class="spinner-border spinner-border-sm me-2"></span>Guardando...';
        });
    });
});

// Event listeners para botones de producto
document.addEventListener('click', function(e) {
    const btnDesactivarProducto = e.target.closest('.btn-desactivar-producto');
    if (btnDesactivarProducto) {
        const productoId = btnDesactivarProducto.getAttribute('data-producto-id');
        confirmarDesactivarProducto(productoId);
    }

    const btnActivarProducto = e.target.closest('.btn-activar-producto');
    if (btnActivarProducto) {
        const productoId = btnActivarProducto.getAttribute('data-producto-id');
        confirmarActivarProducto(productoId);
    }

    const btnEliminarProducto = e.target.closest('.btn-eliminar-producto');
    if (btnEliminarProducto) {
        const productoId = btnEliminarProducto.getAttribute('data-producto-id');
        confirmarEliminarProducto(productoId);
    }
});

// Event listeners para cerrar modales (evitar warning de accesibilidad)
document.getElementById('modalProducto').addEventListener('hidden.bs.modal', function() {
    document.body.focus();
});


function actualizarValidacionOferta() {
    const cantidad = document.getElementById('editOfertaCantidad');
    const precio = document.getElementById('editOfertaPrecio');
    const tieneOferta = Boolean(cantidad.value || precio.value);
    cantidad.required = tieneOferta; precio.required = tieneOferta;
}
document.getElementById('editOfertaCantidad').addEventListener('input', actualizarValidacionOferta);
document.getElementById('editOfertaPrecio').addEventListener('input', actualizarValidacionOferta);

// Permitir desplazar el modal sin alterar importes o cantidades por accidente.
document.getElementById('modalProducto').addEventListener('wheel', event => {
    if (event.target.matches('input[type="number"]') && document.activeElement === event.target) {
        event.target.blur();
    }
}, { passive: true });
