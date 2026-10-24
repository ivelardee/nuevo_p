// Event listeners para botones de categoría
document.addEventListener('click', function(e) {
    // Botón para desactivar categoría
    const btnDesactivarCategoria = e.target.closest('.btn-desactivar-categoria');
    if (btnDesactivarCategoria) {
        const categoriaId = btnDesactivarCategoria.getAttribute('data-categoria-id');
        confirmarDesactivarCategoria(categoriaId);
    }
    // Botón para activar categoría
    const btnActivarCategoria = e.target.closest('.btn-activar-categoria');
    if (btnActivarCategoria) {
        const categoriaId = btnActivarCategoria.getAttribute('data-categoria-id');
        confirmarActivarCategoria(categoriaId);
    }
    // Botón para eliminar categoría
    const btnEliminarCategoria = e.target.closest('.btn-eliminar-categoria');
    if (btnEliminarCategoria) {
        const categoriaId = btnEliminarCategoria.getAttribute('data-categoria-id');
        confirmarEliminarCategoria(categoriaId);
    }
});

// Event listener para cerrar modal (evitar warning de accesibilidad)
document.getElementById('modalCategoria').addEventListener('hidden.bs.modal', function() {
    document.body.focus();
});