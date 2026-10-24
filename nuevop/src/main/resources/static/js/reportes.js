(() => {
    const normalize = value => String(value || '').normalize('NFD').replace(/[\u0300-\u036f]/g, '').toLocaleLowerCase('es').trim();
    const search = document.getElementById('buscarVentaReporte');
    const sales = [...document.querySelectorAll('#tablaVentasReporte [data-report-sale]')];
    const count = document.getElementById('reportSalesCount');
    const noMatch = document.getElementById('noSalesMatch');
    search?.addEventListener('input', () => {
        const query = normalize(search.value);
        let visible = 0;
        sales.forEach(row => {
            row.hidden = !normalize(row.textContent).includes(query);
            if (!row.hidden) visible++;
        });
        if (count) count.textContent = `${visible} de ${sales.length} operación(es)`;
        if (noMatch) {
            noMatch.hidden = visible > 0;
            const message = noMatch.querySelector('span');
            if (message) message.textContent = query ? 'No hay coincidencias para esta búsqueda.' : 'No hay ventas con los filtros seleccionados.';
        }
    });
    const form = document.getElementById('reportFilters');
    const start = document.getElementById('reportDesde');
    const end = document.getElementById('reportHasta');
    const clearDateError = () => end?.setCustomValidity('');
    start?.addEventListener('input', clearDateError);
    end?.addEventListener('input', clearDateError);
    form?.addEventListener('submit', event => {
        if (start?.value && end?.value && start.value > end.value) {
            event.preventDefault();
            end.setCustomValidity('La fecha final debe ser igual o posterior a la fecha inicial.');
            end.reportValidity();
        }
    });
    const localDate = date => `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`;
    document.querySelectorAll('[data-report-period]').forEach(button => button.addEventListener('click', () => {
        if (!form || !start || !end) return;
        const today = /^\d{4}-\d{2}-\d{2}$/.test(form.dataset.today || '') ? new Date(`${form.dataset.today}T12:00:00`) : new Date();
        const from = new Date(today);
        if (button.dataset.reportPeriod === 'month') from.setDate(1);
        else from.setDate(from.getDate() - 6);
        start.value = localDate(from);
        end.value = localDate(today);
        clearDateError();
        form.requestSubmit();
    }));
    document.getElementById('printReportButton')?.addEventListener('click', () => window.print());
    const read = selector => [...document.querySelectorAll(selector)].map(node => ({label: node.dataset.label || '', value: Number(node.dataset.value) || 0}));
    const money = value => new Intl.NumberFormat('es-PE', {style: 'currency', currency: 'PEN', maximumFractionDigits: 2}).format(value);
    const compactMoney = value => `S/ ${new Intl.NumberFormat('es-PE', {notation: 'compact', maximumFractionDigits: 1}).format(value)}`;
    const dateLabel = value => {
        const date = new Date(`${value}T12:00:00`);
        return Number.isNaN(date.getTime()) ? value : date.toLocaleDateString('es-PE', {day: '2-digit', month: 'short'});
    };
    const font = {family: 'Segoe UI, system-ui, sans-serif', size: 11};
    const axis = {grid: {color: '#edf1e7'}, border: {display: false}, ticks: {color: '#92a084', font, padding: 8}};
    const options = {
        responsive: true, maintainAspectRatio: false, animation: false,
        plugins: {legend: {display: false}, tooltip: {backgroundColor: '#264e36', titleFont: font, bodyFont: font, padding: 12, cornerRadius: 8, callbacks: {label: context => money(context.parsed.y ?? context.parsed)}}}
    };
    function chart(canvasId, emptyId, rows, config) {
        const canvas = document.getElementById(canvasId);
        const empty = document.getElementById(emptyId);
        if (!canvas || !empty) return;
        if (!rows.some(row => row.value !== 0) || !window.Chart) {
            canvas.hidden = true;
            empty.hidden = false;
            empty.querySelector('span').textContent = !window.Chart ? 'No se pudo cargar el gráfico. Consulta las tablas del reporte.' : 'Sin ventas para estos filtros.';
            return;
        }
        canvas.hidden = false;
        empty.hidden = true;
        try { new window.Chart(canvas, config); }
        catch (_) {
            canvas.hidden = true;empty.hidden = false;
            empty.querySelector('span').textContent = 'Consulta los resultados en las tablas del reporte.';
        }
    }
    const days = read('.report-day-data').sort((a, b) => a.label.localeCompare(b.label));
    chart('ventasDiasChart', 'ventasDiasEmpty', days, {
        type: 'line', data: {labels: days.map(row => dateLabel(row.label)), datasets: [{label: 'Ventas', data: days.map(row => row.value), borderColor: '#527d43', backgroundColor: '#527d4314', fill: true, tension: .3, borderWidth: 2, pointRadius: days.length > 30 ? 0 : 3, pointHoverRadius: 5, pointBackgroundColor: '#527d43'}]},
        options: {...options, scales: {x: {...axis, grid: {display: false}, ticks: {...axis.ticks, maxTicksLimit: 7, maxRotation: 0}}, y: {...axis, beginAtZero: true, ticks: {...axis.ticks, callback: compactMoney}}}}
    });
    const channels = read('.report-channel-data');
    chart('canalesChart', 'canalesEmpty', channels, {
        type: 'doughnut', data: {labels: channels.map(row => row.label), datasets: [{data: channels.map(row => row.value), backgroundColor: ['#426e45', '#b6cba0'], borderWidth: 4, borderColor: '#fff', hoverOffset: 3}]},
        options: {...options, cutout: '76%', plugins: {...options.plugins, tooltip: {...options.plugins.tooltip, callbacks: {label: context => `${context.label}: ${money(context.parsed)}`}}}}
    });
    const products = read('.report-product-data');
    chart('productosChart', 'productosEmpty', products, {
        type: 'bar', data: {labels: products.map(row => row.label.length > 36 ? row.label.slice(0, 35) + '…' : row.label), datasets: [{label: 'Importe vendido', data: products.map(row => row.value), backgroundColor: ['#527d43', '#749762', '#91ac7c', '#afc39a', '#cbd9bb'], borderRadius: 5, maxBarThickness: 26}]},
        options: {...options, indexAxis: 'y', scales: {x: {...axis, beginAtZero: true, ticks: {...axis.ticks, callback: compactMoney}}, y: {...axis, grid: {display: false}}}, plugins: {...options.plugins, tooltip: {...options.plugins.tooltip, callbacks: {title: contexts => products[contexts[0]?.dataIndex]?.label || '', label: context => money(context.parsed.x)}}}}
    });
})();
