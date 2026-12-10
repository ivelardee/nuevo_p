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

// La validacion definitiva tambien se realiza en el servidor al guardar.
(() => {
    const documento = document.getElementById('editDocumento');
    const nombre = document.getElementById('editClienteNombre');
    const estado = document.getElementById('consultaDocumentoEstado');
    const consultar = document.getElementById('consultarDocumentoCliente');
    const guardar = document.getElementById('modalClienteBoton');
    const modal = document.getElementById('modalCliente');
    const form = documento.form;
    let temporizador, peticion, version = 0, verificado = '';

    function invalidar() {
        clearTimeout(temporizador);
        if (peticion) peticion.abort();
        version++;
        verificado = '';
        nombre.value = '';
        guardar.disabled = true;
        consultar.disabled = false;
        documento.setCustomValidity('Consulta y valida el documento antes de guardar.');
    }

    async function buscar() {
        invalidar();
        const valor = documento.value.trim();
        if (!/^(?:[0-9]{8}|[0-9]{11})$/.test(valor)) {
            estado.textContent = 'Ingresa un DNI de 8 digitos o RUC de 11 digitos.';
            return;
        }
        const actual = version;
        peticion = new AbortController();
        consultar.disabled = true;
        estado.textContent = 'Consultando documento...';
        try {
            const respuesta = await fetch('/clientes/buscar-documento/' + encodeURIComponent(valor), {
                signal: peticion.signal, headers: {Accept: 'application/json'}
            });
            const datos = await respuesta.json();
            if (actual !== version || documento.value.trim() !== valor) return;
            if (!respuesta.ok || datos.error || !datos.nombre_completo) {
                throw new Error(datos.mensaje || 'No se encontraron datos para este documento.');
            }
            nombre.value = datos.nombre_completo;
            verificado = valor;
            documento.setCustomValidity('');
            guardar.disabled = false;
            estado.textContent = 'Documento consultado correctamente.';
        } catch (error) {
            if (error.name !== 'AbortError' && actual === version) {
                estado.textContent = error instanceof SyntaxError ? 'No se pudo consultar. Verifica tu sesion e intenta nuevamente.' : error.message;
            }
        } finally {
            if (actual === version) consultar.disabled = false;
        }
    }
    documento.addEventListener('input', () => {
        invalidar();
        estado.textContent = 'Ingresa un DNI de 8 digitos o RUC de 11 digitos.';
        if (/^(?:[0-9]{8}|[0-9]{11})$/.test(documento.value.trim())) temporizador = setTimeout(buscar, 450);
    });
    consultar.addEventListener('click', buscar);
    form.addEventListener('submit', event => {
        if (verificado !== documento.value.trim()) {
            event.preventDefault();
            buscar();
        }
    });
    modal.addEventListener('shown.bs.modal', () => {
        if (documento.value && document.getElementById('editClienteId').value && nombre.value) {
            clearTimeout(temporizador);if(peticion)peticion.abort();version++;
            verificado=documento.value.trim();documento.setCustomValidity('');guardar.disabled=false;consultar.disabled=false;
            estado.textContent='Datos del cliente registrado. Puedes editar su contacto sin consultar la API.';
        } else if (documento.value) buscar();
        else { invalidar(); estado.textContent = 'Ingresa el documento para consultar sus datos.'; }
    });
    modal.addEventListener('hidden.bs.modal', () => {
        invalidar();
        estado.textContent = 'Ingresa el documento para consultar sus datos.';
    });
})();
