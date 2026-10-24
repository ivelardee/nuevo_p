(() => {
    const form = document.getElementById('detailedReportFilters');
    const desde = document.getElementById('desde');
    const hasta = document.getElementById('hasta');
    const mensaje = document.getElementById('preferenciaMensaje');
    const showMessage = (text, error = false) => {
        if (!mensaje) return;
        mensaje.hidden = false;mensaje.textContent = text;mensaje.dataset.status = error ? 'error' : 'success';
    };
    function validDate(value) {
        if (!/^\d{4}-\d{2}-\d{2}$/.test(value || '')) return false;
        const date = new Date(`${value}T12:00:00`);
        return Number.isFinite(date.getTime()) && `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}` === value;
    }
    function validRange() {
        if (!desde || !hasta) return false;
        hasta.setCustomValidity('');
        if (desde.value && hasta.value && desde.value > hasta.value) {
            hasta.setCustomValidity('La fecha final debe ser igual o posterior a la fecha inicial.');
            hasta.reportValidity();return false;
        }
        return validDate(desde.value) && validDate(hasta.value);
    }
    [desde, hasta].forEach(input => input?.addEventListener('input', () => hasta?.setCustomValidity('')));
    form?.addEventListener('submit', event => { if (!validRange()) event.preventDefault(); });
    document.querySelectorAll('input[name="vista"]').forEach(input => input.addEventListener('change', () => {
        document.querySelectorAll('.details-view-option').forEach(option => option.classList.toggle('is-selected', option.querySelector('input').checked));
        if (validRange()) form.requestSubmit();
    }));
    document.getElementById('guardarFechas')?.addEventListener('click', () => {
        if (!validRange()) { showMessage('Selecciona un rango válido antes de guardar.', true);return; }
        try {
            localStorage.setItem('reporteFechas', JSON.stringify({desde: desde.value, hasta: hasta.value}));
            showMessage('Fechas preferidas guardadas en este navegador.');
        } catch (_) { showMessage('No se pudo guardar la preferencia en este navegador.', true); }
    });
    document.getElementById('usarFechas')?.addEventListener('click', () => {
        try {
            const preference = JSON.parse(localStorage.getItem('reporteFechas'));
            if (!preference) { showMessage('Todavía no hay fechas guardadas.');return; }
            if (!validDate(preference.desde) || !validDate(preference.hasta) || preference.desde > preference.hasta) {
                showMessage('Las fechas guardadas no son válidas. Guarda un nuevo rango.', true);return;
            }
            desde.value = preference.desde;hasta.value = preference.hasta;hasta.setCustomValidity('');
            showMessage('Fechas aplicadas. Pulsa Consultar resultados para actualizar la tabla.');
        } catch (_) { showMessage('No se pudo leer la preferencia guardada.', true); }
    });
    const search = document.getElementById('buscarDetalle');
    const rows = [...document.querySelectorAll('[data-detail-row]')];
    const count = document.getElementById('detailsResultCount');
    const empty = document.getElementById('noDetailMatches');
    const normalize = value => String(value || '').normalize('NFD').replace(/[\u0300-\u036f]/g, '').toLocaleLowerCase('es').trim();
    search?.addEventListener('input', () => {
        const query = normalize(search.value);let matches = 0;
        rows.forEach(row => { row.hidden = !normalize(row.textContent).includes(query);if (!row.hidden) matches++; });
        if (count) count.textContent = `${matches} de ${rows.length} registro(s)`;
        if (empty) empty.hidden = matches > 0;
        const title = document.getElementById('detailsEmptyTitle');
        const message = document.getElementById('detailsEmptyMessage');
        if (title) title.textContent = query ? 'No hay coincidencias' : 'Sin registros para esta consulta';
        if (message) message.textContent = query ? 'Prueba otra palabra o limpia la búsqueda para ver todos los registros.' : 'Prueba con otras fechas o ajusta los filtros seleccionados.';
    });
})();
