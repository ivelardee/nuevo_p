const usuarioModal = new bootstrap.Modal(document.getElementById('modalNuevoUsuario'));

function prepararNuevoUsuario() {
    document.getElementById('modalNuevoUsuarioLabel').innerHTML = '<i class="bi bi-plus-circle me-2"></i> Nuevo Usuario';
    document.querySelector('#modalNuevoUsuario button[type="submit"]').innerHTML = '<i class="bi bi-save me-2"></i>Guardar Usuario';
    document.getElementById('formNuevoUsuario').reset();
    document.getElementById('fotoBase64').value = '';
    document.getElementById('previewFoto').style.display = 'none';
    document.getElementById('inputFoto').required = true;
    
    // Habilitar campos del formulario por si acaso
    habilitarFormularioUsuario(true);
    
    usuarioModal.show();
}

function togglePasswordVisibility(btn) {
    const input = btn.parentElement.querySelector('input');
    const icono = btn.querySelector('i');
    
    if (input.type === 'password') {
        input.type = 'text';
        icono.classList.replace('bi-eye-slash', 'bi-eye');
    } else {
        input.type = 'password';
        icono.classList.replace('bi-eye', 'bi-eye-slash');
    }
}

function capturarFoto(event) {
    const archivo = event.target.files[0];
    if (!archivo) return;

    const lector = new FileReader();
    lector.onload = function(e) {
        const base64 = e.target.result;
        document.getElementById('fotoBase64').value = base64;
        
        // Mostrar preview
        document.getElementById('imagenPreview').src = base64;
        document.getElementById('previewFoto').style.display = 'block';
        
        console.log('Foto capturada exitosamente');
    };
    lector.readAsDataURL(archivo);
}

document.getElementById('modalNuevoUsuario').addEventListener('hidden.bs.modal', function() {
    document.getElementById('formNuevoUsuario').reset();
    document.getElementById('fotoBase64').value = '';
    document.getElementById('previewFoto').style.display = 'none';
    
    // Mover el foco fuera del modal para evitar warning de accesibilidad
    document.body.focus();
});

document.addEventListener('DOMContentLoaded', function() {
    document.querySelectorAll('form[data-disable-on-submit]').forEach(form => {
        form.addEventListener('submit', () => {
            const submitBtn = form.querySelector('button[type="submit"]');
            if (!submitBtn) return;
            submitBtn.disabled = true;
            submitBtn.dataset.originalText = submitBtn.innerHTML;
            submitBtn.innerHTML = '<span class="spinner-border spinner-border-sm me-2"></span>Guardando...';
        });
    });

    const idInput = document.querySelector('#formNuevoUsuario input[name="id"]');
    if (idInput && idInput.value) {
        // Verificar si es el usuario admin (ID=1)
        const esAdmin = (idInput.value === '1');
        
        if (esAdmin) {
            // Si es admin, mostrar mensaje y deshabilitar edición
            document.getElementById('modalNuevoUsuarioLabel').innerHTML = '<i class="bi bi-shield-lock-fill me-2"></i> Administrador Protegido';
            document.querySelector('#modalNuevoUsuario button[type="submit"]').innerHTML = '<i class="bi bi-lock me-2"></i>No se puede editar';
            document.getElementById('inputFoto').required = false;
            
            // Deshabilitar todos los campos del formulario
            habilitarFormularioUsuario(false);
            
            // Mostrar alerta
            Swal.fire({
                title: 'Acceso Restringido',
                text: 'El administrador del sistema no puede ser modificado.',
                icon: 'warning',
                confirmButtonText: 'Entendido'
            });
        } else {
            // Usuario normal, permitir edición
            document.getElementById('modalNuevoUsuarioLabel').innerHTML = '<i class="bi bi-pencil-square me-2"></i> Editar Usuario';
            document.querySelector('#modalNuevoUsuario button[type="submit"]').innerHTML = '<i class="bi bi-save me-2"></i>Guardar Cambios';
            document.getElementById('inputFoto').required = false;
            habilitarFormularioUsuario(true);
        }
        
        usuarioModal.show();
    }
});

// Función para habilitar/deshabilitar el formulario de usuario
function habilitarFormularioUsuario(habilitar) {
    const inputs = document.querySelectorAll('#formNuevoUsuario input, #formNuevoUsuario select, #formNuevoUsuario button[type="submit"]');
    inputs.forEach(input => {
        if (habilitar) {
            input.removeAttribute('disabled');
        } else {
            if (input.type !== 'button' && input.getAttribute('type') !== 'button') {
                input.setAttribute('disabled', 'disabled');
            }
        }
    });
    
    // El botón de cancelar siempre debe estar habilitado
    const cancelBtn = document.querySelector('#modalNuevoUsuario .btn-secondary');
    if (cancelBtn) {
        cancelBtn.removeAttribute('disabled');
    }
}

// Event listeners para botones de usuario
document.addEventListener('click', function(e) {
    const btnDesactivarUsuario = e.target.closest('.btn-desactivar-usuario');
    if (btnDesactivarUsuario) {
        const usuarioId = btnDesactivarUsuario.getAttribute('data-usuario-id');
        confirmarDesactivarUsuario(usuarioId);
    }

    const btnActivarUsuario = e.target.closest('.btn-activar-usuario');
    if (btnActivarUsuario) {
        const usuarioId = btnActivarUsuario.getAttribute('data-usuario-id');
        confirmarActivarUsuario(usuarioId);
    }

    const btnEliminarUsuario = e.target.closest('.btn-eliminar-usuario');
    if (btnEliminarUsuario) {
        const usuarioId = btnEliminarUsuario.getAttribute('data-usuario-id');
        confirmarEliminarUsuario(usuarioId);
    }
});

// Funciones de confirmación con protección para admin
function confirmarDesactivarUsuario(id) {
    // Validar que no sea el administrador (ID=1)
    if (id == 1) {
        Swal.fire({
            title: 'Acción no permitida',
            text: 'No se puede desactivar al administrador del sistema.',
            icon: 'error',
            confirmButtonColor: '#dc3545',
            confirmButtonText: 'Aceptar'
        });
        return false;
    }
    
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

function confirmarActivarUsuario(id) {
    // Validar que no sea el administrador (ID=1)
    if (id == 1) {
        Swal.fire({
            title: 'Acción no permitida',
            text: 'No se puede activar/desactivar al administrador del sistema.',
            icon: 'error',
            confirmButtonColor: '#dc3545',
            confirmButtonText: 'Aceptar'
        });
        return false;
    }
    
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

function confirmarEliminarUsuario(id) {
    // Validar que no sea el administrador (ID=1)
    if (id == 1) {
        Swal.fire({
            title: 'Acción no permitida',
            text: 'No se puede eliminar al administrador del sistema.',
            icon: 'error',
            confirmButtonColor: '#dc3545',
            confirmButtonText: 'Aceptar'
        });
        return false;
    }
    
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
