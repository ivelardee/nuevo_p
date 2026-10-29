document.addEventListener('DOMContentLoaded', () => {
    const button = document.querySelector('.public-menu-toggle');
    const menu = document.getElementById('publicPrimaryNav');
    if (!button || !menu) return;

    const compact = window.matchMedia('(max-width: 1100px)');
    const setOpen = (requested) => {
        const isOpen = compact.matches && requested;
        menu.classList.toggle('is-open', isOpen);
        button.setAttribute('aria-expanded', String(isOpen));
        button.setAttribute('aria-label', isOpen ? 'Cerrar menú de navegación' : 'Abrir menú de navegación');
    };

    button.addEventListener('click', () => setOpen(!menu.classList.contains('is-open')));
    menu.addEventListener('click', (event) => {
        if (event.target.closest('a')) setOpen(false);
    });
    document.addEventListener('click', (event) => {
        if (!event.target.closest('.catalogo-header')) setOpen(false);
    });
    document.addEventListener('keydown', (event) => {
        if (event.key === 'Escape' && menu.classList.contains('is-open')) {
            setOpen(false);
            button.focus();
        }
    });
    compact.addEventListener('change', () => setOpen(false));
    setOpen(false);
});
