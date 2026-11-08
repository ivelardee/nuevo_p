// Limpiar formulario de producto
function limpiarFormularioProducto() {
    document.getElementById('editProductoId').value = '';
    document.getElementById('editNombre').value = '';
    document.getElementById('editPrecio').value = '';
    document.getElementById('editCategoria').value = '';
    document.getElementById('editDescripcion').value = '';
    document.getElementById('editStock').value = '0';
    document.getElementById('modalProductoTitulo').textContent = 'Registrar Producto';
    document.getElementById('modalProductoBoton').textContent = 'REGISTRAR EN ALMACÉN';
}

// Editar producto
function editarProducto(button) {
    const id = button.getAttribute('data-id');
    // Aquí se haría una llamada AJAX para obtener los datos del producto
    // Por ahora, se asume que se redirige a la página de edición
    window.location.href = '/productos/editar/' + id;
}

// Limpiar formulario de categoría
function limpiarFormularioCategoria() {
    document.getElementById('editCategoriaId').value = '';
    document.getElementById('editCategoria').value = '';
    document.getElementById('modalCategoriaTitulo').textContent = 'Registrar Categoría';
    document.getElementById('modalCategoriaBoton').textContent = 'REGISTRAR';
}

// Editar categoría
function editarCategoria(button) {
    const id = button.getAttribute('data-id');
    const nombre = button.getAttribute('data-nombre');
    
    document.getElementById('editCategoriaId').value = id;
    const inputNombre = document.querySelector('#modalCategoria input[type="text"]');
    if (inputNombre) {
        inputNombre.value = nombre;
    }
    document.getElementById('modalCategoriaTitulo').textContent = 'Editar Categoría';
    document.getElementById('modalCategoriaBoton').textContent = 'ACTUALIZAR';
}

// Limpiar formulario de cliente
function limpiarFormularioCliente() {
    document.getElementById('editClienteId').value = '';
    document.getElementById('editDocumento').value = '';
    document.getElementById('editClienteNombre').value = '';
    document.getElementById('editCelular').value = '';
    document.getElementById('editCorreo').value = '';
    document.getElementById('editDireccion').value = '';
    document.getElementById('modalClienteTitulo').textContent = 'Registrar Cliente';
    document.getElementById('modalClienteBoton').textContent = 'REGISTRAR';
}

// Editar cliente
function editarCliente(button) {
    const id = button.getAttribute('data-id');
    const documento = button.getAttribute('data-documento');
    const nombre = button.getAttribute('data-nombre');
    const celular = button.getAttribute('data-celular') || '';
    const correo = button.getAttribute('data-correo') || '';
    const direccion = button.getAttribute('data-direccion') || '';
    
    document.getElementById('editClienteId').value = id;
    document.getElementById('editDocumento').value = documento;
    document.getElementById('editClienteNombre').value = nombre;
    document.getElementById('editCelular').value = celular;
    document.getElementById('editCorreo').value = correo;
    document.getElementById('editDireccion').value = direccion;
    document.getElementById('modalClienteTitulo').textContent = 'Editar Cliente';
    document.getElementById('modalClienteBoton').textContent = 'ACTUALIZAR';
}

// Preparar nuevo producto (compatible con código existente)
function prepararNuevoProducto() {
    limpiarFormularioProducto();
    const modal = new bootstrap.Modal(document.getElementById('modalProducto'));
    modal.show();
}


// Función genérica para confirmación de acciones
function confirmarAccion(titulo, mensaje, url) {
    Swal.fire({
        title: titulo,
        text: mensaje,
        icon: 'warning',
        showCancelButton: true,
        confirmButtonColor: '#212529',
        cancelButtonColor: '#6c757d',
        confirmButtonText: 'Sí, confirmar',
        cancelButtonText: 'Cancelar',
        allowOutsideClick: false,
        allowEscapeKey: true
    }).then((result) => {
        if (result.isConfirmed) {
            window.enviarOperacion(url);
        }
    });
    return false;
}

// Función para confirmación de activación de categoría
function confirmarActivarCategoria(id) {
    confirmarAccion(
        '¿Activar esta categoría?',
        'La categoría será visible y disponible para usar en productos.',
        '/categorias/cambiar-estado/' + id
    );
}

// Función para confirmación de desactivación de categoría
function confirmarDesactivarCategoria(id) {
    confirmarAccion(
        '¿Desactivar esta categoría?',
        'La categoría no estará disponible para nuevos productos.',
        '/categorias/cambiar-estado/' + id
    );
}

// Función para confirmación de eliminación de categoría
function confirmarEliminarCategoria(id) {
    Swal.fire({
        title: '¿Seguro que desea eliminar esta categoría?',
        text: 'Esta acción no puede deshacerse. Se eliminará la categoría del sistema.',
        icon: 'error',
        showCancelButton: true,
        confirmButtonColor: '#dc3545',
        cancelButtonColor: '#6c757d',
        confirmButtonText: 'Sí, eliminar',
        cancelButtonText: 'Cancelar',
        allowOutsideClick: false,
        allowEscapeKey: true
    }).then((result) => {
        if (result.isConfirmed) {
            window.enviarOperacion('/categorias/eliminar/' + id);
        }
    });
    return false;
}

// Función para confirmación de eliminación de perfil
function confirmarEliminarPerfil(id) {
    Swal.fire({
        title: '¿Seguro que desea eliminar este perfil?',
        text: 'Esta acción no puede deshacerse. Se eliminará el perfil del sistema.',
        icon: 'error',
        showCancelButton: true,
        confirmButtonColor: '#dc3545',
        cancelButtonColor: '#6c757d',
        confirmButtonText: 'Sí, eliminar',
        cancelButtonText: 'Cancelar',
        allowOutsideClick: false,
        allowEscapeKey: true
    }).then((result) => {
        if (result.isConfirmed) {
            window.enviarOperacion('/perfiles/eliminar/' + id);
        }
    });
    return false;
}

// Función para confirmación de cambio de estado de perfil
function confirmarCambioEstadoPerfil(id, estaActivo) {
    // Convertir string "true"/"false" a booleano
    const activo = estaActivo === true || estaActivo === 'true';
    const titulo = activo ? '¿Desactivar este perfil?' : '¿Activar este perfil?';
    const mensaje = activo ? 'El perfil no estará disponible para asignar a usuarios.' : 'El perfil estará disponible para asignar a usuarios.';
    
    Swal.fire({
        title: titulo,
        text: mensaje,
        icon: 'warning',
        showCancelButton: true,
        confirmButtonColor: '#212529',
        cancelButtonColor: '#6c757d',
        confirmButtonText: 'Sí, confirmar',
        cancelButtonText: 'Cancelar',
        allowOutsideClick: false,
        allowEscapeKey: true
    }).then((result) => {
        if (result.isConfirmed) {
            fetch('/perfiles/toggle-estado/' + id, {
                method: 'POST'
            })
            .then(response => response.json())
            .then(data => {
                if (data.success) {
                    location.reload();
                } else {
                    Swal.fire({
                        title: 'Error',
                        text: 'Error: ' + data.mensaje,
                        icon: 'error',
                        confirmButtonText: 'Aceptar'
                    });
                }
            })
            .catch(err => {
                Swal.fire({
                    title: 'Error',
                    text: 'Error al guardar: ' + err.message,
                    icon: 'error',
                    confirmButtonText: 'Aceptar'
                });
            });
        }
    });
    return false;
}

// Función para confirmación de desactivación de usuario
function confirmarDesactivarUsuario(id) {
    Swal.fire({
        title: '¿Desactivar este usuario?',
        text: 'El usuario no podrá acceder al sistema hasta que sea reactivado.',
        icon: 'warning',
        showCancelButton: true,
        confirmButtonColor: '#212529',
        cancelButtonColor: '#6c757d',
        confirmButtonText: 'Sí, desactivar',
        cancelButtonText: 'Cancelar',
        allowOutsideClick: false,
        allowEscapeKey: true
    }).then((result) => {
        if (result.isConfirmed) {
            window.enviarOperacion('/usuarios/cambiar-estado/' + id);
        }
    });
    return false;
}

// Función para confirmación de activación de usuario
function confirmarActivarUsuario(id) {
    Swal.fire({
        title: '¿Activar este usuario?',
        text: 'El usuario podrá acceder nuevamente al sistema.',
        icon: 'success',
        showCancelButton: true,
        confirmButtonColor: '#212529',
        cancelButtonColor: '#6c757d',
        confirmButtonText: 'Sí, activar',
        cancelButtonText: 'Cancelar',
        allowOutsideClick: false,
        allowEscapeKey: true
    }).then((result) => {
        if (result.isConfirmed) {
            window.enviarOperacion('/usuarios/cambiar-estado/' + id);
        }
    });
    return false;
}

// Función para confirmación de eliminación de usuario
function confirmarEliminarUsuario(id) {
    Swal.fire({
        title: '¿Seguro que desea eliminar este usuario?',
        text: 'Esta acción no puede deshacerse. Se eliminará el usuario del sistema.',
        icon: 'error',
        showCancelButton: true,
        confirmButtonColor: '#dc3545',
        cancelButtonColor: '#6c757d',
        confirmButtonText: 'Sí, eliminar',
        cancelButtonText: 'Cancelar',
        allowOutsideClick: false,
        allowEscapeKey: true
    }).then((result) => {
        if (result.isConfirmed) {
            window.enviarOperacion('/usuarios/eliminar/' + id);
        }
    });
    return false;
}

// Función para confirmación de creación de usuario
function confirmarCrearUsuario() {
    // Esta función se ejecuta al hacer submit del formulario
    return true; // Permite el submit normal
}

// Función para confirmación de desactivación de producto
function confirmarDesactivarProducto(id) {
    Swal.fire({
        title: '¿Desactivar este producto?',
        text: 'El producto no estará disponible para nuevas ventas.',
        icon: 'warning',
        showCancelButton: true,
        confirmButtonColor: '#212529',
        cancelButtonColor: '#6c757d',
        confirmButtonText: 'Sí, desactivar',
        cancelButtonText: 'Cancelar',
        allowOutsideClick: false,
        allowEscapeKey: true
    }).then((result) => {
        if (result.isConfirmed) {
            window.enviarOperacion('/productos/cambiar-estado/' + id);
        }
    });
    return false;
}

// Función para confirmación de activación de producto
function confirmarActivarProducto(id) {
    Swal.fire({
        title: '¿Activar este producto?',
        text: 'El producto estará disponible para nuevas ventas.',
        icon: 'success',
        showCancelButton: true,
        confirmButtonColor: '#212529',
        cancelButtonColor: '#6c757d',
        confirmButtonText: 'Sí, activar',
        cancelButtonText: 'Cancelar',
        allowOutsideClick: false,
        allowEscapeKey: true
    }).then((result) => {
        if (result.isConfirmed) {
            window.enviarOperacion('/productos/cambiar-estado/' + id);
        }
    });
    return false;
}

// Función para confirmación de eliminación permanente de producto
function confirmarEliminarProducto(id) {
    Swal.fire({
        title: '¿Seguro que desea eliminar de forma permanente este producto?',
        text: 'Esta acción no puede deshacerse. Se eliminará el producto del sistema.',
        icon: 'error',
        showCancelButton: true,
        confirmButtonColor: '#dc3545',
        cancelButtonColor: '#6c757d',
        confirmButtonText: 'Sí, eliminar permanentemente',
        cancelButtonText: 'Cancelar',
        allowOutsideClick: false,
        allowEscapeKey: true
    }).then((result) => {
        if (result.isConfirmed) {
            window.enviarOperacion('/productos/eliminar/' + id);
        }
    });
    return false;
}

// Función para confirmación de eliminación de cliente
function confirmarEliminarCliente(id) {
    Swal.fire({
        title: '¿Seguro que desea eliminar este cliente?',
        text: 'Esta acción no puede deshacerse. Se eliminará el cliente del sistema.',
        icon: 'error',
        showCancelButton: true,
        confirmButtonColor: '#dc3545',
        cancelButtonColor: '#6c757d',
        confirmButtonText: 'Sí, eliminar',
        cancelButtonText: 'Cancelar',
        allowOutsideClick: false,
        allowEscapeKey: true
    }).then((result) => {
        if (result.isConfirmed) {
            window.enviarOperacion('/clientes/eliminar/' + id);
        }
    });
    return false;
}
