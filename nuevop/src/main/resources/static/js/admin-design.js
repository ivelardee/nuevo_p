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
    const mobile = window.matchMedia('(max-width: 991.98px)');
    const main = document.querySelector('main');
    const content = document.getElementById('moduleNavigationContent');
    const anchor = document.createComment('Posición del menú de escritorio');
    navigation.before(anchor);
    function sync() {
        const open = navigation.classList.contains('module-menu-open');
        content.hidden = mobile.matches && !open;
        navigation.querySelector('.module-menu-toggle').setAttribute('aria-expanded', String(mobile.matches && open));
    }
    function placeNavigation() {
        navigation.classList.remove('module-menu-open');
        if (mobile.matches && main) main.prepend(navigation);
        else anchor.after(navigation);
        sync();
    }
    new MutationObserver(sync).observe(navigation, { attributes: true, attributeFilter: ['class'] });
    mobile.addEventListener('change', placeNavigation);
    placeNavigation();
    document.querySelectorAll('.table-responsive').forEach(region => {
        region.tabIndex = 0;
        region.setAttribute('role', 'region');
        region.setAttribute('aria-label', 'Tabla de datos. Desplázate horizontalmente para ver todas las columnas.');
    });
    sync();
});
