document.addEventListener('DOMContentLoaded', () => {
    const validColor = value => /^#[0-9a-f]{6}$/i.test(value || '');
    if (validColor(document.body.dataset.primary)) document.documentElement.style.setProperty('--green', document.body.dataset.primary);
    if (validColor(document.body.dataset.accent)) document.documentElement.style.setProperty('--accent', document.body.dataset.accent);
    if (validColor(document.body.dataset.primary)) document.documentElement.style.setProperty('--catalog-primary', document.body.dataset.primary);
    if (validColor(document.body.dataset.accent)) document.documentElement.style.setProperty('--catalog-accent', document.body.dataset.accent);
    const navigation = [...document.querySelectorAll('.catalogo-header [data-public-section]')];
    const sections = ['nosotros', 'bienestar', 'videos'].map(id => document.getElementById(id)).filter(Boolean);
    let requestedSection = null;
    let requestTimer;
    let scheduled = false;
    function markSection(id) {
        navigation.forEach(link => {
            const active = link.dataset.publicSection === id;
            link.classList.toggle('is-active', active);
            if (active) link.setAttribute('aria-current', id === 'inicio' ? 'page' : 'location');
            else link.removeAttribute('aria-current');
        });
    }
    function sectionAtScroll() {
        if (requestedSection) return markSection(requestedSection);
        const header = document.querySelector('.catalogo-header');
        const limit = (header?.getBoundingClientRect().height || 80) + 130;
        let active = 'inicio';
        sections.forEach(section => { if (section.getBoundingClientRect().top <= limit) active = section.id; });
        markSection(active);
    }
    function requestSection(id) {
        requestedSection = id;
        markSection(id);
        clearTimeout(requestTimer);
        requestTimer = setTimeout(() => { requestedSection = null; sectionAtScroll(); }, 1200);
    }
    navigation.forEach(link => {
        if (link.dataset.publicSection !== 'catalogo') {
            link.addEventListener('click', () => requestSection(link.dataset.publicSection));
        }
    });
    function fromHash() {
        const id = window.location.hash.slice(1);
        if (sections.some(section => section.id === id)) requestSection(id);
        else sectionAtScroll();
    }
    window.addEventListener('hashchange', fromHash);
    window.addEventListener('scroll', () => {
        if (scheduled) return;
        scheduled = true;
        requestAnimationFrame(() => { scheduled = false; sectionAtScroll(); });
    }, {passive: true});
    ['wheel', 'touchstart'].forEach(event => window.addEventListener(event, () => { requestedSection = null; }, {passive: true}));
    fromHash();

    const slides = [...document.querySelectorAll('.home-slide')];
    let current = 0;
    document.querySelectorAll('[data-slide-step]').forEach(button => button.addEventListener('click', () => {
        if (slides.length < 2) return;
        current = (current + Number(button.dataset.slideStep) + slides.length) % slides.length;
        slides.forEach((slide, index) => { slide.hidden = index !== current; });
        document.getElementById('slidePosition').textContent = `${current + 1} / ${slides.length}`;
    }));
});
