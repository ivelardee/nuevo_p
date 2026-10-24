document.addEventListener('DOMContentLoaded', () => {
    const navigation = document.getElementById('appNavigation');
    if (!navigation) return;
    const search = document.getElementById('moduleSearch');
    const groups = [...navigation.querySelectorAll('.module-group')];
    const menu = document.getElementById('moduleMenu');
    const normalize = text => text.normalize('NFD').replace(/[\u0300-\u036f]/g, '').toLocaleLowerCase('es').trim();
    search?.addEventListener('input', () => {
        const term = normalize(search.value);
        let visible = 0;
        [...menu.children].forEach(item => {
            const details = item.querySelector('details');
            if (details) {
                const groupMatches = normalize(details.querySelector('summary').textContent).includes(term);
                let matches = 0;
                item.querySelectorAll('.module-children li').forEach(child => {
                    const link = child.querySelector('a[href]');
                    const match = !!link && (!term || groupMatches || normalize(link.textContent).includes(term));
                    child.hidden = !match;
                    if (match) matches++;
                });
                item.hidden = !matches;
                details.open = term ? matches > 0 : !!item.querySelector('a.active');
                visible += matches;
            } else {
                item.hidden = !normalize(item.textContent).includes(term);
                if (!item.hidden) visible++;
            }
        });
        document.getElementById('moduleSearchEmpty').hidden = visible > 0;
    });
    const backdrop = document.createElement('button');
    backdrop.className = 'module-navigation-backdrop';
    backdrop.type = 'button';
    backdrop.tabIndex = -1;
    backdrop.setAttribute('aria-label', 'Cerrar menú de módulos');
    document.body.append(backdrop);
    const mobile = window.matchMedia('(max-width: 991.98px)');
    const main = document.querySelector('main');
    function sync() {
        const open = mobile.matches && navigation.classList.contains('module-menu-open');
        backdrop.classList.toggle('visible', open);
        navigation.inert = mobile.matches && !open;
        if (main) main.inert = open;
        document.querySelectorAll('.module-menu-toggle').forEach(button => button.setAttribute('aria-expanded', String(open)));
    }
    function close() {
        navigation.classList.remove('module-menu-open');
        sync();
        document.querySelector('.module-menu-toggle')?.focus();
    }
    backdrop.addEventListener('click', close);
    navigation.querySelector('.module-navigation-close')?.addEventListener('click', close);
    new MutationObserver(sync).observe(navigation, { attributes: true, attributeFilter: ['class'] });
    mobile.addEventListener('change', () => { navigation.classList.remove('module-menu-open'); sync(); });
    document.querySelectorAll('.module-menu-toggle').forEach(button => button.addEventListener('click', () => {
        sync();
        if (navigation.classList.contains('module-menu-open')) search?.focus();
    }));
    navigation.addEventListener('keydown', event => {
        if (event.key !== 'Tab' || !mobile.matches || !navigation.classList.contains('module-menu-open')) return;
        const focusable = [...navigation.querySelectorAll('a[href],input,button,summary')].filter(el => el.getClientRects().length > 0);
        const first = focusable[0], last = focusable[focusable.length - 1];
        if (event.shiftKey && document.activeElement === first) { event.preventDefault(); last.focus(); }
        else if (!event.shiftKey && document.activeElement === last) { event.preventDefault(); first.focus(); }
    });
    document.querySelectorAll('.table-responsive').forEach(region => {
        region.tabIndex = 0;
        region.setAttribute('role', 'region');
        region.setAttribute('aria-label', 'Tabla de datos. Desplázate horizontalmente para ver todas las columnas.');
    });
    sync();
});
