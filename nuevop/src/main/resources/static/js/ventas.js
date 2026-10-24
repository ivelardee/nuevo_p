let totalGeneral = 0;
let cart = [];

// 1. Agregar al carrito desde el catálogo de tarjetas (Llamada limpia y segura)
function agregarAlCarritoDesdeAtributos(elemento) {
    const id = elemento.getAttribute('data-id');
    const nombre = elemento.getAttribute('data-nombre');
    const precio = parseFloat(elemento.getAttribute('data-precio'));
    
    agregarAlCarritoDirecto(id, nombre, precio);
}

// 2. Función base para inyectar en la lista derecha
function agregarAlCarritoDirecto(id, nombre, precio) {
    const itemExistente = cart.find(item => item.id == id);
    
    if (itemExistente) {
        itemExistente.can += 1;
        itemExistente.sub = itemExistente.pre * itemExistente.can;
    } else {
        cart.push({ 
            id: id, 
            nom: nombre, 
            pre: precio, 
            can: 1, 
            sub: precio 
        });
    }
    renderTable();
}

// 3. Abrir tu Modal de Detalle Guía mediante llamada API
function abrirDetalleCatalogo(idProducto) {
    fetch(`/productos/api/${idProducto}`)
        .then(response => {
            if (!response.ok) throw new Error('Error al traer detalles');
            return response.json();
        })
        .then(producto => {
            // Rellenar información textual
            document.getElementById('modal-nombre').textContent = producto.nombre;
            document.getElementById('modal-categoria').textContent = producto.categoria ? producto.categoria.nombre : 'General';
            document.getElementById('modal-precio').textContent = `S/ ${producto.precio.toFixed(2)}`;
            document.getElementById('modal-descripcion').textContent = producto.descripcion || 'Este producto no cuenta con descripción detallada en este momento.';
            document.getElementById('modal-stock').textContent = producto.stock;
            
            // Renderizar carrusel de fotos
            const contenedorCarrusel = document.getElementById('carrusel-contenido');
            contenedorCarrusel.innerHTML = ''; 

            if (producto.imagenes && producto.imagenes.length > 0) {
                producto.imagenes.forEach((img, index) => {
                    const activeClass = index === 0 ? 'active' : '';
                    const carruselItem = `
                        <div class="carousel-item ${activeClass} carousel-image-frame">
                            <img src="${img.rutaImagen}" class="d-block w-100 h-100 object-contain" alt="Foto">
                        </div>
                    `;
                    contenedorCarrusel.insertAdjacentHTML('beforeend', carruselItem);
                });
            } else {
                contenedorCarrusel.innerHTML = `
                    <div class="carousel-item active carousel-image-frame">
                        <img src="/css/no-image.png" class="d-block w-100 h-100 object-contain" alt="Sin imagen">
                    </div>
                `;
            }

            // Configurar botón de añadir dentro de tu modal guía
            const btnAdd = document.getElementById('btnDetAdd');
            btnAdd.onclick = function() {
                agregarAlCarritoDirecto(producto.id, producto.nombre, producto.precio);
                
                // Cerrar modal de forma segura e independiente
                const modalEl = document.getElementById('modalDetalleCatalogo');
                if (window.bootstrap) {
                    const modalInstance = window.bootstrap.Modal.getInstance(modalEl) || new window.bootstrap.Modal(modalEl);
                    modalInstance.hide();
                } else {
                    // Fallback directo de CSS si bootstrap falla
                    modalEl.classList.remove('show');
                    document.body.classList.remove('modal-open');
                    const backdrop = document.querySelector('.modal-backdrop');
                    if (backdrop) backdrop.remove();
                }
            };

            // Mostrar modal de forma segura
            const modalEl = document.getElementById('modalDetalleCatalogo');
            if (window.bootstrap) {
                const modalInstance = window.bootstrap.Modal.getInstance(modalEl) || new window.bootstrap.Modal(modalEl);
                modalInstance.show();
            } else {
                Swal.fire({
                    title: 'Error',
                    text: 'Error de carga de Bootstrap. Recarga la página con Ctrl + F5',
                    icon: 'error',
                    confirmButtonText: 'Aceptar'
                });
            }
        })
        .catch(err => {
            console.error(err);
            Swal.fire({
                title: 'Error',
                text: 'No se pudo cargar la ficha técnica del producto.',
                icon: 'error',
                confirmButtonText: 'Aceptar'
            });
        });
}

// 4. Modificar cantidad del pedido desde el input numérico
function cambiarCantidad(index, nuevaCantidad) {
    const cant = parseInt(nuevaCantidad);
    if (isNaN(cant) || cant <= 0) {
        removeItem(index);
        return;
    }
    cart[index].can = cant;
    cart[index].sub = cart[index].pre * cant;
    renderTable();
}

// 5. Dibujar tabla derecha de venta
function renderTable() {
    const body = document.getElementById('cartBody');
    const msgVacio = document.getElementById('carritoVacio');
    body.innerHTML = '';
    totalGeneral = 0;

    if (cart.length === 0) {
        msgVacio.classList.remove('d-none');
    } else {
        msgVacio.classList.add('d-none');
    }

    cart.forEach((item, index) => {
        totalGeneral += item.sub;
        body.innerHTML += `
        <tr>
            <td class="fw-bold text-dark small text-wrap">
                ${item.nom}
                <div class="small text-muted font-monospace">S/ ${item.pre.toFixed(2)} c/u</div>
            </td>
            <td class="text-center">
                <input type="number" class="form-control form-control-sm text-center border-0 bg-light fw-bold cart-qty-input" 
                       value="${item.can}" min="1" data-index="${index}">
            </td>
            <td class="text-end fw-bold text-dark">S/ ${item.sub.toFixed(2)}</td>
            <td class="text-center">
                <button type="button" class="btn btn-link text-danger p-0 cart-remove" data-index="${index}">
                    <i class="bi bi-trash"></i>
                </button>
            </td>
        </tr>`;
    });
    
    document.getElementById('labelTotal').innerText = `S/ ${totalGeneral.toFixed(2)}`;
}

// 6. Eliminar elemento del carrito
function removeItem(index) {
    cart.splice(index, 1);
    renderTable();
}

document.addEventListener('change', event => {
    if (event.target.matches('.cart-qty-input')) {
        cambiarCantidad(Number(event.target.dataset.index), event.target.value);
    }
});

document.addEventListener('click', event => {
    const button = event.target.closest('.cart-remove');
    if (button) {
        removeItem(Number(button.dataset.index));
    }
});

// 7. Buscador en tiempo real
function filtrarProductos() {
    const inputBuscar = document.getElementById('filtroBuscar');
    if (!inputBuscar) return;

    const busqueda = inputBuscar.value.toLowerCase();
    const tarjetas = document.querySelectorAll('#grillaProductos .col');

    tarjetas.forEach(col => {
        const nombreTarjeta = col.querySelector('.text-nombre-tarjeta');
        const categoriaTarjeta = col.querySelector('.text-categoria-tarjeta');

        const nombreText = nombreTarjeta ? nombreTarjeta.textContent.toLowerCase() : "";
        const categoriaText = categoriaTarjeta ? categoriaTarjeta.textContent.toLowerCase() : "";
        
        if (nombreText.includes(busqueda) || categoriaText.includes(busqueda)) {
            col.classList.remove('d-none');
        } else {
            col.classList.add('d-none');
        }
    });
}

// 8. Abrir Modal de Cobro (Tu original intacto)
function abrirModalVenta() {
    if (cart.length === 0) {
        Swal.fire({
            title: 'Atención',
            text: 'Agregue productos primero antes de cobrar.',
            icon: 'warning',
            confirmButtonText: 'Aceptar'
        });
        return;
    }
    
    const cuerpo = document.getElementById('mCuerpo');
    cuerpo.innerHTML = cart.map(i => 
        `<div class="d-flex justify-content-between border-bottom py-1">
            <span>${i.can}x ${i.nom}</span>
            <b>S/ ${i.sub.toFixed(2)}</b>
        </div>`).join('');
        
    document.getElementById('mTotalLabel').innerText = `S/ ${totalGeneral.toFixed(2)}`;
    
    const modalEl = document.getElementById('modalVenta');
    if (window.bootstrap) {
        const modalInstance = window.bootstrap.Modal.getInstance(modalEl) || new window.bootstrap.Modal(modalEl);
        modalInstance.show();
    }
}

// 9. Buscar cliente por DNI/RUC (Tu original intacto)
function buscarCliente() {
    const doc = document.getElementById('mDoc').value.trim();
    const nomI = document.getElementById('mNom');
    if(doc.length < 8) {
        Swal.fire({
            title: 'Atención',
            text: 'Ingrese un documento válido',
            icon: 'warning',
            confirmButtonText: 'Aceptar'
        });
        return;
    }
    
    nomI.value = "Buscando...";
    fetch('/ventas/buscar-cliente/' + doc)
        .then(r => r.json())
        .then(data => {
            const res = data.data || data;
            const nombre = res.nombre_completo || res.razon_social || res.nombre_o_razon_social || res.nombreCompleto;
            if (nombre) {
                nomI.value = nombre;
            } else {
                nomI.value = "";
                Swal.fire({
                    title: 'Advertencia',
                    text: 'No encontrado.',
                    icon: 'warning',
                    confirmButtonText: 'Aceptar'
                });
            }
        }).catch(() => {
            nomI.value = "";
            Swal.fire({
                title: 'Error',
                text: 'Error de conexión.',
                icon: 'error',
                confirmButtonText: 'Aceptar'
            });
        });
}

// 10. Guardar la venta en Base de Datos (Tu original intacto)
function guardarVentaAuto() {
    const nom = document.getElementById('mNom').value;
    if (!nom || nom === "Buscando...") {
        Swal.fire({
            title: 'Advertencia',
            text: 'Primero valide un cliente',
            icon: 'warning',
            confirmButtonText: 'Aceptar'
        });
        return;
    }
    
    const formData = new URLSearchParams();
    formData.append('tipoComprobante', document.getElementById('mTipoDoc').value);
    formData.append('clienteDocumento', document.getElementById('mDoc').value);
    formData.append('clienteNombre', nom);
    
    cart.forEach(i => {
         formData.append('productoIds', i.id);
         formData.append('cantidades', i.can);
    });

    fetch('/ventas/procesar-automatica', { method: 'POST', body: formData })
        .then(r => r.json())
        .then(data => {
            if (data.status === "success") {
                document.getElementById('btnGuardarAuto').classList.add('d-none');
                document.getElementById('accionesPost').classList.replace('d-none', 'd-flex');
                Swal.fire({
                    title: '¡Listo!',
                    text: 'Venta guardada.',
                    icon: 'success',
                    confirmButtonText: 'Aceptar'
                });
            } else {
                Swal.fire({
                    title: 'Error',
                    text: 'Error: ' + data.message,
                    icon: 'error',
                    confirmButtonText: 'Aceptar'
                });
            }
        });
}

// 11. Imprimir PDF (Tu original intacto)
function descargarTicketPDF() {
    const { jsPDF } = window.jspdf;
    const doc = new jsPDF({ unit: 'mm', format: [80, 150] });
    doc.setFontSize(10).text("ACCESO APP SAC", 40, 10, { align: "center" });
    doc.setFontSize(8).text(`CLIENTE: ${document.getElementById('mNom').value}`, 5, 20);
    doc.autoTable({
        startY: 30,
        theme: 'plain',
        styles: { fontSize: 7 },
        head: [['Cant', 'Prod', 'Total']],
        body: cart.map(i => [i.can, i.nom, i.sub.toFixed(2)])
    });
    const pdfUrl = doc.output('bloburl');
    window.open(pdfUrl, '_blank', 'width=800,height=600');
}

// 12. WhatsApp (Tu original intacto)
function enviarWhatsApp() {
    const msg = `*Ticket Acceso App*%0ATotal: *S/ ${totalGeneral.toFixed(2)}*`;
    window.open(`https://api.whatsapp.com/send?text=${msg}`, '_blank');
}

// Event listeners para cerrar modales (evitar warning de accesibilidad)
document.getElementById('modalDetalleCatalogo').addEventListener('hidden.bs.modal', function() {
    document.body.focus();
});

document.getElementById('modalVenta').addEventListener('hidden.bs.modal', function() {
    document.body.focus();
});
