document.addEventListener('DOMContentLoaded', () => {
    const navigation = document.getElementById('appNavigation');
    if (!navigation) return;
    const groups = [...navigation.querySelectorAll('.module-group')];
    groups.forEach(group => {
        group.hidden = !group.querySelector('a[href]');
        const details = group.querySelector('details');
        details.addEventListener('toggle', () => {
            if (details.open && !document.getElementById("moduleSearch")?.value.trim()) groups.forEach(other => {
                if (other !== group) other.querySelector('details').open = false;
            });
        });
    });

    function updateNavigation() {
        const current = new URL(location.href);
        const links = [...navigation.querySelectorAll('a[href]')];
        let active = links.find(link => {
            const url = new URL(link.href);
            return url.origin === current.origin && url.pathname === current.pathname
                && url.hash === current.hash;
        });
        active ||= links.find(link => {
            const url = new URL(link.href);
            return url.origin === current.origin && url.pathname === current.pathname;
        });
        links.forEach(link => {
            link.classList.toggle('active', link === active);
            if (link === active) link.setAttribute('aria-current', 'page');
            else link.removeAttribute('aria-current');
        });
        const label = navigation.querySelector('.module-menu-current');
        if (label) label.textContent = active?.textContent.trim()
            || document.querySelector('.module-page-header h2')?.textContent.trim() || 'Inicio';
        if (active) {
            const details = active.closest('details');
            if (details) details.open = true;
        }
    }

    const tabs = [...document.querySelectorAll('[data-bs-toggle="tab"]')];
    function selectTab() {
        const tab = tabs.find(tab => tab.dataset.bsTarget === location.hash);
        if (tab && window.bootstrap?.Tab) bootstrap.Tab.getOrCreateInstance(tab).show();
        updateNavigation();
    }
    tabs.forEach(tab => tab.addEventListener('shown.bs.tab', () => {
        const url = new URL(location.href);
        url.hash = tab.dataset.bsTarget;
        history.replaceState(null, '', url);
        updateNavigation();
    }));
    // Hash changes also handle links to another submodule on the same page.
    window.addEventListener('hashchange', selectTab);
    selectTab();

    document.querySelectorAll('.module-menu-toggle').forEach(button => {
        button.addEventListener('click', () => {
            const open = navigation.classList.toggle('module-menu-open');
            button.setAttribute('aria-expanded', String(open));
        });
    });
    navigation.addEventListener('click', event => {
        if (!event.target.closest('a')) return;
        if (navigation.classList.contains('module-menu-open')) navigation.querySelector('.module-menu-toggle')?.focus();
        navigation.classList.remove('module-menu-open');
        document.querySelectorAll('.module-menu-toggle').forEach(button => button.setAttribute('aria-expanded', 'false'));
    });
    document.addEventListener('keydown', event => {
        if (event.key !== 'Escape' || !navigation.classList.contains('module-menu-open')) return;
        navigation.classList.remove('module-menu-open');
        const button = document.querySelector('.module-menu-toggle');
        button?.setAttribute('aria-expanded', 'false');
        button?.focus();
    });
});
