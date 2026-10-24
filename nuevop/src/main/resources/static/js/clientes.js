// Event listeners para botones de cliente
document.addEventListener('click', function(e) {
    const btnEliminarCliente = e.target.closest('.btn-eliminar-cliente');
    if (btnEliminarCliente) {
        const clienteId = btnEliminarCliente.getAttribute('data-cliente-id');
        confirmarEliminarCliente(clienteId);
    }
});

// Event listener para cerrar modal (evitar warning de accesibilidad)
document.getElementById('modalCliente').addEventListener('hidden.bs.modal', function() {
    document.body.focus();
});
