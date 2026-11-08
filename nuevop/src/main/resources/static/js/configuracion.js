(function initializeConfiguracion() {
    const tabs = Array.from(document.querySelectorAll('.config-tabs [data-config-target]'));
    const panels = tabs.map(button => document.querySelector(button.dataset.configTarget));
    const savebar = document.querySelector('.brand-savebar');
    function selectTab(button, updateLocation = true) {
        tabs.forEach((tab, index) => {
            const selected = tab === button;
            tab.classList.toggle('active', selected);
            tab.setAttribute('aria-selected', String(selected));
            tab.tabIndex = selected ? 0 : -1;
            const panel = panels[index];
            if (panel) {
                panel.hidden = !selected;
                panel.style.display = selected ? 'block' : 'none';
                panel.classList.toggle('active', selected);
                panel.classList.toggle('show', selected);
            }
        });
        if (savebar) savebar.hidden = !['#marca', '#contacto'].includes(button.dataset.configTarget);
        if (updateLocation) history.replaceState(null, '', button.dataset.configTarget);
    }
    tabs.forEach((button, index) => {
        button.addEventListener('click', event => {
            event?.preventDefault();
            selectTab(button);
        });
        button.addEventListener('keydown', event => {
            let next;
            if (event.key === 'ArrowRight') next = (index + 1) % tabs.length;
            else if (event.key === 'ArrowLeft') next = (index + tabs.length - 1) % tabs.length;
            else if (event.key === 'Home') next = 0;
            else if (event.key === 'End') next = tabs.length - 1;
            else return;
            event.preventDefault();
            tabs[next].focus();
            selectTab(tabs[next]);
        });
    });
    function selectFromHash() {
        const selected = tabs.find(tab => tab.dataset.configTarget === window.location.hash) || tabs.find(tab => tab.classList.contains('active')) || tabs[0];
        if (selected) selectTab(selected, false);
    }
    window.addEventListener('hashchange', selectFromHash);
    selectFromHash();

    const preview = document.getElementById('brandPreview');
    if (preview?.dataset.previewPrimary) {
        preview.style.setProperty('--preview-primary', preview.dataset.previewPrimary);
    }
    if (preview?.dataset.previewAccent) {
        preview.style.setProperty('--preview-accent', preview.dataset.previewAccent);
    }

    document.querySelector('[name="colorPrimario"]')?.addEventListener('input', e => preview?.style.setProperty('--preview-primary', e.target.value));
    document.querySelector('[name="colorSecundario"]')?.addEventListener('input', e => preview?.style.setProperty('--preview-accent', e.target.value));

    document.querySelectorAll('.btn-eliminar-slide').forEach(button => {
        button.addEventListener('click', event => {
            event.preventDefault();
            if (!window.Swal) {
                if (window.confirm(button.title + '?')) {
                    window.enviarOperacion(`/configuracion/slider/eliminar/${button.dataset.id}`);
                }
                return;
            }
            Swal.fire({
                title: '¿Eliminar slide?',
                text: 'Esta acción no se puede deshacer.',
                icon: 'warning',
                showCancelButton: true,
                confirmButtonColor: '#dc3545',
                confirmButtonText: 'Eliminar',
                cancelButtonText: 'Cancelar'
            }).then(result => {
                if (result.isConfirmed) window.enviarOperacion(`/configuracion/slider/eliminar/${button.dataset.id}`);
            });
        });
    });

    document.querySelectorAll('.btn-editar-slide').forEach(button => {
        button.addEventListener('click', () => {
            document.getElementById('editSlideId').value = button.dataset.id || '';
            document.getElementById('editSlideTitulo').value = button.dataset.titulo || '';
            document.getElementById('editSlideDescripcion').value = button.dataset.descripcion || '';
            document.getElementById('editSlideBoton').value = button.dataset.textoBoton || '';
            document.getElementById('editSlideEnlace').value = button.dataset.enlace || '';
            document.getElementById('editSlideOrden').value = button.dataset.orden || 0;
        });
    });
})();
