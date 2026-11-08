// Limpiar modal de nuevo perfil cuando se cierra
document.getElementById('modalNuevoPerfil').addEventListener('hidden.bs.modal', function() {
    document.getElementById('formNuevoPerfil').reset();
    document.getElementById('perfilId').value = '';
    document.getElementById('perfilNombre').value = '';
    document.querySelectorAll('.opcion-checkbox').forEach(cb => cb.checked = false);
    
    // Mover el foco fuera del modal para evitar warning de accesibilidad
    document.body.focus();
});

// Limpiar modal de permisos cuando se cierra
document.getElementById('modalPermisosPerfil').addEventListener('hidden.bs.modal', function() {
    // Mover el foco fuera del modal para evitar warning de accesibilidad
    document.body.focus();
});

// Limpiar modal de edición cuando se cierra
document.getElementById('modalEditarPerfil').addEventListener('hidden.bs.modal', function() {
    // Limpiar campos y resetear estado
    document.getElementById('editPerfilId').value = '';
    document.getElementById('editPerfilNombre').value = '';
    document.getElementById('editPerfilAdvertencia').style.display = 'none';
    document.querySelectorAll('.edit-opcion-checkbox').forEach(cb => {
        cb.checked = false;
        cb.disabled = false;
    });
    // Mover el foco fuera del modal
    document.body.focus();
});

// Manejar clicks en botones de edición
document.querySelectorAll('.btn-editar-perfil').forEach(btn => {
    btn.addEventListener('click', function() {
        const id = this.getAttribute('data-perfil-id');
        const nombre = this.getAttribute('data-perfil-nombre');
        cargarEdicion(id, nombre);
    });
});

// Manejar clicks en botones de permisos
document.querySelectorAll('.btn-permisos-perfil').forEach(btn => {
    btn.addEventListener('click', function() {
        const id = this.getAttribute('data-perfil-id');
        const nombre = this.getAttribute('data-perfil-nombre');
        cargarPermisos(id, nombre);
    });
});

// Cargar permisos del perfil en el modal
function cargarPermisos(perfilId, perfilNombre) {
    document.getElementById('permisoPerfilNombre').textContent = perfilNombre;
    document.getElementById('btnGuardarPermisos').setAttribute('data-perfil-id', perfilId);
    
    // Verificar si es el perfil Administrador (ID=1)
    const esPerfilAdmin = (perfilId == 1);
    
    if (esPerfilAdmin) {
        // Mostrar mensaje de que no se puede modificar
        document.getElementById('permisosContainer').innerHTML = 
            '<div class="alert alert-danger alert2"><i class="bi bi-shield-lock-fill me-2"></i> El perfil Administrador del sistema no puede ser modificado.</div>';
        document.getElementById('btnGuardarPermisos').disabled = true;
        document.getElementById('btnGuardarPermisos').style.opacity = '0.5';
        return;
    } else {
        document.getElementById('btnGuardarPermisos').disabled = false;
        document.getElementById('btnGuardarPermisos').style.opacity = '1';
    }
    
    // Cargar permisos actuales y todas las opciones del sistema
    Promise.all([
        fetch('/perfiles/api/' + perfilId + '/permisos').then(r => r.json()),
        fetch('/perfiles/api/opciones').then(r => r.json())
    ]).then(([permisosActuales, todasOpciones]) => {
        generarTablaPermisos(perfilId, todasOpciones, permisosActuales);
    }).catch(err => {
        console.error('Error cargando permisos:', err);
        document.getElementById('permisosContainer').innerHTML = 
            '<div class="alert alert-danger alert2">Error al cargar los permisos</div>';
    });
}

// Generar tabla de permisos
function generarTablaPermisos(perfilId, todasOpciones, permisosActuales) {
    const container = document.getElementById('permisosContainer');
    
    if (!todasOpciones || todasOpciones.length === 0) {
        container.innerHTML = '<div class="alert alert-info alert2">No hay módulos disponibles en el sistema.</div>';
        return;
    }

    const permisosMap = {};
    permisosActuales.forEach(permiso => {
        if (permiso.opcion) {
            permisosMap[permiso.opcion.id] = permiso;
        }
    });

    let html = `
        <table class="table table-bordered table-hover">
            <thead class="table-dark text-white">
                <tr>
                    <th>Módulo</th>
                    <th class="text-center table-col-15">Ver</th>
                    <th class="text-center table-col-15">Crear</th>
                    <th class="text-center table-col-15">Editar</th>
                    <th class="text-center table-col-15">Eliminar</th>
                </tr>
            </thead>
            <tbody>
    `;

    todasOpciones.forEach(opcion => {
        const permiso = permisosMap[opcion.id] || {};

        html += `
            <tr>
                <td class="fw-bold">
                    <i class="bi bi-module me-2 text-primary"></i>${opcion.nombre}
                </td>
                <td class="text-center">
                    <input type="checkbox" class="form-check-input permiso-checkbox" 
                           data-perfil-id="${perfilId}" data-opcion-id="${opcion.id}" 
                           data-permiso="ver" ${permiso.puedeVer ? 'checked' : ''}>
                </td>
                <td class="text-center">
                    <input type="checkbox" class="form-check-input permiso-checkbox" 
                           data-perfil-id="${perfilId}" data-opcion-id="${opcion.id}" 
                           data-permiso="crear" ${permiso.puedeCrear ? 'checked' : ''}>
                </td>
                <td class="text-center">
                    <input type="checkbox" class="form-check-input permiso-checkbox" 
                           data-perfil-id="${perfilId}" data-opcion-id="${opcion.id}" 
                           data-permiso="editar" ${permiso.puedeEditar ? 'checked' : ''}>
                </td>
                <td class="text-center">
                    <input type="checkbox" class="form-check-input permiso-checkbox" 
                           data-perfil-id="${perfilId}" data-opcion-id="${opcion.id}" 
                           data-permiso="eliminar" ${permiso.puedeEliminar ? 'checked' : ''}>
                </td>
            </tr>
        `;
    });

    html += `
            </tbody>
        <tr>
    `;
    container.innerHTML = html;
}

// Guardar permisos
document.getElementById('btnGuardarPermisos').addEventListener('click', function() {
    const perfilId = this.getAttribute('data-perfil-id');
    
    // Verificar si es el perfil Administrador (ID=1)
    if (perfilId == 1) {
        Swal.fire({
            title: 'Acción no permitida',
            text: 'No se pueden modificar los permisos del perfil Administrador.',
            icon: 'error',
            confirmButtonText: 'Aceptar'
        });
        return;
    }
    
    const checkboxes = document.querySelectorAll('.permiso-checkbox');
    
    const permisosAGuardar = [];
    checkboxes.forEach(cb => {
        if (cb.checked) {
            permisosAGuardar.push({
                perfilId: parseInt(cb.getAttribute('data-perfil-id')),
                opcionId: parseInt(cb.getAttribute('data-opcion-id')),
                permiso: cb.getAttribute('data-permiso')
            });
        }
    });

    // Enviar permisos al servidor
    fetch('/perfiles/permisos/guardar-todos', {
        method: 'POST',
        headers: {
            'Content-Type': 'application/json'
        },
        body: JSON.stringify({
            perfilId: perfilId,
            permisos: permisosAGuardar
        })
    })
    .then(r => r.json())
    .then(data => {
        if (data.success) {
            Swal.fire({
                title: '¡Listo!',
                text: 'Permisos guardados correctamente',
                icon: 'success',
                confirmButtonText: 'Aceptar'
            });
            bootstrap.Modal.getInstance(document.getElementById('modalPermisosPerfil')).hide();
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
});

// Cargar datos para edición
function cargarEdicion(id, nombre) {
    // Verificar si es el perfil Administrador (ID=1)
    const esPerfilAdmin = (id == 1);
    
    document.getElementById('editPerfilId').value = id;
    document.getElementById('editPerfilNombre').value = nombre;
    
    if (esPerfilAdmin) {
        // Mostrar advertencia y deshabilitar campos
        document.getElementById('editPerfilAdvertencia').style.display = 'block';
        document.getElementById('editPerfilNombre').disabled = true;
        document.getElementById('btnActualizarPerfil').disabled = true;
        document.getElementById('btnActualizarPerfil').style.opacity = '0.5';
        
        // Deshabilitar todos los checkboxes
        document.querySelectorAll('.edit-opcion-checkbox').forEach(cb => {
            cb.disabled = true;
        });
    } else {
        // Habilitar todo para edición normal
        document.getElementById('editPerfilAdvertencia').style.display = 'none';
        document.getElementById('editPerfilNombre').disabled = false;
        document.getElementById('btnActualizarPerfil').disabled = false;
        document.getElementById('btnActualizarPerfil').style.opacity = '1';
        
        document.querySelectorAll('.edit-opcion-checkbox').forEach(cb => {
            cb.disabled = false;
        });
    }
    
    // Desmarcar todos los checkboxes de edición
    document.querySelectorAll('.edit-opcion-checkbox').forEach(cb => cb.checked = false);
    
    // Marcar los módulos actuales (si los hay)
    fetch('/perfiles/api/' + id + '/opciones')
        .then(response => response.json())
        .then(data => {
            data.forEach(opcionId => {
                const checkbox = document.getElementById('editOpcion_' + opcionId);
                if (checkbox) {
                    checkbox.checked = true;
                }
            });
        })
        .catch(err => console.log('No hay opciones asignadas aún'));
}

// Event listener para botón de cambio de estado
document.addEventListener('click', function(e) {
    const btnToggleEstado = e.target.closest('.btn-toggle-estado');
    if (btnToggleEstado) {
        const perfilId = btnToggleEstado.getAttribute('data-perfil-id');
        const activo = btnToggleEstado.getAttribute('data-activo') === 'true';
        confirmarCambioEstadoPerfil(perfilId, activo);
    }

    const btnEliminarPerfil = e.target.closest('.btn-eliminar-perfil');
    if (btnEliminarPerfil) {
        const perfilId = btnEliminarPerfil.getAttribute('data-perfil-id');
        confirmarEliminarPerfil(perfilId);
    }
});

// Confirmar cambio de estado (con protección)
function confirmarCambioEstadoPerfil(id, estaActivo) {
    // Verificar si es el perfil Administrador (ID=1)
    if (id == 1) {
        Swal.fire({
            title: 'Acción no permitida',
            text: 'No se puede cambiar el estado del perfil Administrador del sistema.',
            icon: 'error',
            confirmButtonText: 'Aceptar'
        });
        return;
    }
    
    const titulo = estaActivo ? '¿Desactivar este perfil?' : '¿Activar este perfil?';
    const mensaje = estaActivo ? 'El perfil no estará disponible para asignar a usuarios.' : 'El perfil estará disponible para asignar a usuarios.';
    
    Swal.fire({
        title: titulo,
        text: mensaje,
        icon: 'warning',
        showCancelButton: true,
        confirmButtonColor: '#212529',
        cancelButtonColor: '#6c757d',
        confirmButtonText: 'Sí, confirmar',
        cancelButtonText: 'Cancelar'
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
                        text: data.mensaje,
                        icon: 'error',
                        confirmButtonText: 'Aceptar'
                    });
                }
            })
            .catch(err => {
                Swal.fire({
                    title: 'Error',
                    text: 'Error al cambiar el estado',
                    icon: 'error',
                    confirmButtonText: 'Aceptar'
                });
            });
        }
    });
}

// Confirmar eliminación de perfil (con protección)
function confirmarEliminarPerfil(id) {
    // Verificar si es el perfil Administrador (ID=1)
    if (id == 1) {
        Swal.fire({
            title: 'Acción no permitida',
            text: 'No se puede eliminar el perfil Administrador del sistema.',
            icon: 'error',
            confirmButtonText: 'Aceptar'
        });
        return;
    }
    
    Swal.fire({
        title: '¿Seguro que desea eliminar este perfil?',
        text: 'Esta acción no puede deshacerse.',
        icon: 'error',
        showCancelButton: true,
        confirmButtonColor: '#dc3545',
        cancelButtonColor: '#6c757d',
        confirmButtonText: 'Sí, eliminar',
        cancelButtonText: 'Cancelar'
    }).then((result) => {
        if (result.isConfirmed) {
            window.enviarOperacion('/perfiles/eliminar/' + id);
        }
    });
}
