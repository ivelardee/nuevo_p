function filtrarCategorias() {
const inputBusqueda = document.getElementById('searchInputCategorias');
if (!inputBusqueda) return;

const filtro = inputBusqueda.value.toLowerCase();
const tabla = document.querySelector('table tbody');
if (!tabla) return;

const filas = tabla.querySelectorAll('tr:not(.fila-sin-resultados)');
let filasVisibles = 0;

filas.forEach(fila => {
const texto = fila.innerText.toLowerCase();
if (texto.includes(filtro)) {
    fila.style.display = '';
    filasVisibles++;
} else {
    fila.style.display = 'none';
}
});

let mensajeNoResultados = tabla.querySelector('.fila-sin-resultados');
if (filasVisibles === 0) {
if (!mensajeNoResultados) {
    mensajeNoResultados = document.createElement('tr');
    mensajeNoResultados.className = 'fila-sin-resultados';
    mensajeNoResultados.innerHTML = '<td colspan="4" class="text-center text-muted py-5"><i class="bi bi-search display-4 d-block mb-2 text-secondary"></i> No se encontraron categorías.</td>';
    tabla.appendChild(mensajeNoResultados);
}
mensajeNoResultados.style.display = '';
} else {
if (mensajeNoResultados) {
    mensajeNoResultados.style.display = 'none';
}
}
}
