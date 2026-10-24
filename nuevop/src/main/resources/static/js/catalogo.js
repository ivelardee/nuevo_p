document.addEventListener('DOMContentLoaded', () => {
    if (document.body.dataset.catalogPrimary) {
        document.body.style.setProperty('--catalog-primary', document.body.dataset.catalogPrimary);
    }
    if (document.body.dataset.catalogAccent) {
        document.body.style.setProperty('--catalog-accent', document.body.dataset.catalogAccent);
    }

    const searchInput = document.getElementById('catalogSearch');
    const categoryInputs = Array.from(document.querySelectorAll('.category-filter'));
    const allCategoryInput = categoryInputs.find(input => input.value === 'all');
    const priceFilter = document.getElementById('priceFilter');
    const priceValue = document.getElementById('priceValue');
    const stockOnly = document.getElementById('stockOnly');
    const sortProducts = document.getElementById('sortProducts');
    const productsGrid = document.getElementById('productsGrid');
    const emptyProducts = document.getElementById('emptyProducts');
    const visibleCount = document.getElementById('visibleCount');
    const cartCount = document.getElementById('cartCount');
    const productCards = Array.from(document.querySelectorAll('.product-card'));
    const detailModalElement = document.getElementById('productDetailModal');
    const detailModal = detailModalElement ? new bootstrap.Modal(detailModalElement) : null;
    const detailCarousel = document.getElementById('detailCarousel');
    const detailCarouselInner = document.getElementById('detailCarouselInner');
    const detailName = document.getElementById('detailName');
    const detailCategory = document.getElementById('detailCategory');
    const detailPrice = document.getElementById('detailPrice');
    const detailStock = document.getElementById('detailStock');
    const detailStockStatus = document.getElementById('detailStockStatus');
    const detailDescription = document.getElementById('detailDescription');
    const detailAddButton = document.getElementById('detailAddButton');
    const cartModalBody = document.getElementById('cartModalBody');
    const favoritesModalBody = document.getElementById('favoritesModalBody');

    function money(value) {
        return Number(value || 0).toLocaleString('es-PE', {
            minimumFractionDigits: 2,
            maximumFractionDigits: 2
        });
    }

    function selectedCategories() {
        if (!allCategoryInput || allCategoryInput.checked) {
            return ['all'];
        }
        return categoryInputs
            .filter(input => input.checked && input.value !== 'all')
            .map(input => input.value);
    }

    function syncCategoryChecks(changedInput) {
        if (!allCategoryInput) {
            return;
        }
        if (changedInput === allCategoryInput && allCategoryInput.checked) {
            categoryInputs
                .filter(input => input !== allCategoryInput)
                .forEach(input => input.checked = false);
            return;
        }
        if (changedInput !== allCategoryInput && changedInput.checked) {
            allCategoryInput.checked = false;
        }
        const anySpecificChecked = categoryInputs.some(input => input.value !== 'all' && input.checked);
        if (!anySpecificChecked) {
            allCategoryInput.checked = true;
        }
    }

    function sortVisibleCards(cards) {
        const mode = sortProducts.value;
        const sorted = [...cards].sort((a, b) => {
            const nameA = a.dataset.name || '';
            const nameB = b.dataset.name || '';
            const priceA = Number(a.dataset.price || 0);
            const priceB = Number(b.dataset.price || 0);

            if (mode === 'az') {
                return nameA.localeCompare(nameB, 'es');
            }
            if (mode === 'priceAsc') {
                return priceA - priceB;
            }
            if (mode === 'priceDesc') {
                return priceB - priceA;
            }
            return productCards.indexOf(a) - productCards.indexOf(b);
        });

        sorted.forEach(card => productsGrid.appendChild(card));
    }

    function applyFilters() {
        const query = (searchInput.value || '').trim().toLowerCase();
        const maxPrice = Number(priceFilter.value || 0);
        const categories = selectedCategories();
        const requireStock = stockOnly.checked;
        let shown = 0;
        const visibleCards = [];

        productCards.forEach(card => {
            const name = card.dataset.name || '';
            const price = Number(card.dataset.price || 0);
            const stock = Number(card.dataset.stock || 0);
            const category = card.dataset.category || 'none';
            const matchesSearch = !query || name.includes(query);
            const matchesPrice = price <= maxPrice;
            const matchesStock = !requireStock || stock > 0;
            const matchesCategory = categories.includes('all') || categories.includes(category);
            const isVisible = matchesSearch && matchesPrice && matchesStock && matchesCategory;

            card.classList.toggle('d-none', !isVisible);
            if (isVisible) {
                shown++;
                visibleCards.push(card);
            }
        });

        sortVisibleCards(visibleCards);
        visibleCount.textContent = shown;
        emptyProducts.classList.toggle('d-none', shown > 0);
        priceValue.textContent = money(maxPrice);
    }

    async function requireLogin() {
        const result = await Swal.fire({
            title: 'Inicia sesion',
            text: 'Necesitas iniciar sesion para usar el carrito y favoritos.',
            icon: 'info',
            showCancelButton: true,
            confirmButtonText: 'Iniciar sesion',
            cancelButtonText: 'Seguir viendo'
        });
        if (result.isConfirmed) window.location.href = '/login?redirect=/catalogo';
    }

    async function catalogRequest(url) {
        const response = await fetch(url, { method: 'POST' });
        const data = await response.json();
        if (response.status === 401 || data.status === 'login_required') {
            await requireLogin();
            return null;
        }
        if (!response.ok) throw new Error(data.message || 'No se pudo completar la operacion.');
        cartCount.textContent = data.carritoCantidad || 0;
        return data;
    }

    async function addToCart(productId) {
        try {
            const data = await catalogRequest(`/catalogo/carrito/agregar/${productId}`);
            if (data) {
                renderCart(data);
                Swal.fire({toast:true,position:'top-end',timer:1400,showConfirmButton:false,icon:'success',title:'Producto agregado'});
            }
        } catch (error) {
            Swal.fire('No se pudo agregar', error.message, 'warning');
        }
    }

    async function loadState() {
        const response = await fetch('/catalogo/estado', {
            headers: { 'Accept': 'application/json' }
        });
        const data = await response.json().catch(() => ({}));
        if (response.status === 401 || data.status === 'login_required') {
            await requireLogin();
            return null;
        }
        if (!response.ok) {
            throw new Error(data.message || 'No se pudo cargar la informacion.');
        }
        cartCount.textContent = data.carritoCantidad || 0;
        return data;
    }

    function renderCart(data) {
        if (!data.carrito.length) {
            cartModalBody.innerHTML = `
                <div class="cart-empty">
                    <span class="cart-empty__icon"><i class="bi bi-bag"></i></span>
                    <h6>Tu carrito esta vacio</h6>
                    <p>Explora el catalogo y agrega tus productos naturales favoritos.</p>
                    <button type="button" class="cart-continue" data-bs-dismiss="offcanvas">Seguir explorando</button>
                </div>`;
            return;
        }
        cartModalBody.innerHTML = `
            <div class="cart-summary-top">
                <span>${data.carritoCantidad} ${data.carritoCantidad === 1 ? 'producto' : 'productos'} en tu carrito</span>
                <strong>Listo para continuar</strong>
            </div>
            <div class="cart-items">
                ${data.carrito.map(item => `
                    <article class="cart-item">
                        <div class="cart-item__image-wrap">
                            <img src="${item.imagen}" alt="${item.nombre}" class="cart-item__image">
                        </div>
                        <div class="cart-item__info">
                            <strong>${item.nombre}</strong>
                            <span>S/ ${money(item.precio)} por unidad</span>${item.ofertaCantidad && item.ofertaPrecio ? `<small>${item.ofertaCantidad} por S/ ${money(item.ofertaPrecio)}</small>` : ''}
                            <div class="cart-item__meta">
                                <span class="cart-quantity"><i class="bi bi-box-seam"></i> ${item.cantidad} und.</span>
                                <strong>S/ ${money(item.subtotal)}</strong>
                            </div>
                        </div>
                        <button class="remove-cart" data-id="${item.id}" title="Quitar del carrito" aria-label="Quitar ${item.nombre}">
                            <i class="bi bi-trash3"></i>
                        </button>
                    </article>`).join('')}
            </div>
            <div class="cart-total-card">
                <div>
                    <span>Total estimado</span>
                    <small>Impuestos incluidos</small>
                </div>
                <strong>S/ ${money(data.total)}</strong>
            </div>
            <a href="/checkout" class="cart-checkout-link">
                Finalizar compra <i class="bi bi-arrow-right"></i>
            </a>`;
    }

    function renderFavorites(data) {
        if (!data.favoritos.length) {
            favoritesModalBody.innerHTML = '<div class="text-center text-muted py-5"><i class="bi bi-heart display-4 d-block mb-2"></i>No tienes productos favoritos.</div>';
            return;
        }
        favoritesModalBody.innerHTML = `<div class="row g-3">${data.favoritos.map(item => `<div class="col-md-6"><div class="border p-3 d-flex gap-3 align-items-center"><img src="${item.imagen}" alt="" class="favorite-thumb"><div class="flex-grow-1"><strong>${item.nombre}</strong><div class="text-success">S/ ${money(item.precio)}</div></div><button class="btn btn-sm btn-outline-danger remove-favorite" data-id="${item.id}"><i class="bi bi-heartbreak"></i></button></div></div>`).join('')}</div>`;
    }

    function stockStatus(stock, min) {
        if (stock <= 0) {
            return { text: 'Agotado', className: 'detail-stock-status detail-stock-status--out' };
        }
        if (stock <= min) {
            return { text: 'Stock bajo', className: 'detail-stock-status detail-stock-status--low' };
        }
        return { text: 'Disponible', className: 'detail-stock-status detail-stock-status--ok' };
    }

    function imagePlaceholder() {
        return `
            <div class="detail-image-placeholder">
                <i class="bi bi-image"></i>
            </div>
        `;
    }

    function openProductDetail(productId) {
        if (!detailModal || !productId) {
            return;
        }

        const detailData = document.getElementById(`productDetail-${productId}`);
        if (!detailData) {
            return;
        }

        detailName.textContent = detailData.dataset.name || 'Producto';
        detailCategory.textContent = detailData.dataset.category || 'Sin categoria';
        detailPrice.textContent = detailData.dataset.price || 'S/ 0.00';
        detailStock.textContent = detailData.dataset.stock || '0';
        detailDescription.textContent = detailData.dataset.description || 'Este producto no cuenta con descripcion registrada.';
        const stock = Number(detailData.dataset.stock || 0);
        const stockMin = Number(detailData.dataset.stockMin || 10);
        const status = stockStatus(stock, stockMin);
        detailStockStatus.textContent = status.text;
        detailStockStatus.className = status.className;

        const images = Array.from(detailData.querySelectorAll('.product-detail-image'))
            .map(image => image.dataset.src)
            .filter(Boolean);

        if (images.length === 0) {
            detailCarouselInner.innerHTML = `<div class="carousel-item active">${imagePlaceholder()}</div>`;
        } else {
            detailCarouselInner.innerHTML = images.map((src, index) => `
                <div class="carousel-item ${index === 0 ? 'active' : ''}">
                    <img src="${src}" class="d-block w-100 detail-image" alt="${detailData.dataset.name || 'Producto'}">
                </div>
            `).join('');
        }

        const controls = detailCarousel.querySelectorAll('.carousel-control-prev, .carousel-control-next');
        controls.forEach(control => control.classList.toggle('d-none', images.length <= 1));

        detailAddButton.disabled = stock <= 0;
        detailAddButton.innerHTML = stock <= 0
            ? '<i class="bi bi-slash-circle me-2"></i>Agotado'
            : '<i class="bi bi-cart3 me-2"></i>Agregar';
        detailAddButton.onclick = stock <= 0 ? null : () => addToCart(productId);
        detailModal.show();
    }

    categoryInputs.forEach(input => {
        input.addEventListener('change', () => {
            syncCategoryChecks(input);
            applyFilters();
        });
    });

    [searchInput, priceFilter, stockOnly, sortProducts].forEach(input => {
        input.addEventListener('input', applyFilters);
        input.addEventListener('change', applyFilters);
    });

    document.querySelectorAll('.favorite-btn').forEach(button => {
        button.addEventListener('click', async event => {
            event.stopPropagation();
            try {
                const productId = button.closest('.product-card').dataset.productId;
                const data = await catalogRequest(`/catalogo/favoritos/${productId}`);
                if (!data) return;
                button.classList.toggle('is-active', data.favorito);
                button.querySelector('i').className = data.favorito ? 'bi bi-heart-fill' : 'bi bi-heart';
                renderFavorites(data);
            } catch (error) { Swal.fire('Error', error.message, 'error'); }
        });
    });

    document.querySelectorAll('.add-btn').forEach(button => {
        button.addEventListener('click', event => {
            event.stopPropagation();
            const card = button.closest('.product-card');
            if (Number(card?.dataset.stock || 0) <= 0) {
                return;
            }
            addToCart(card.dataset.productId);
        });
    });

    document.getElementById('openCartButton').addEventListener('click', async () => {
        cartModalBody.innerHTML = '<div class="text-center text-muted py-5"><div class="spinner-border text-success mb-3" role="status"></div><div>Cargando carrito...</div></div>';
        try {
            const data = await loadState();
            if (data) renderCart(data);
        } catch (error) {
            Swal.fire('No se pudo abrir el carrito', error.message, 'error');
        }
    });
    document.getElementById('openFavoritesButton').addEventListener('click', async () => {
        favoritesModalBody.innerHTML = '<div class="text-center text-muted py-5"><div class="spinner-border text-success mb-3" role="status"></div><div>Cargando favoritos...</div></div>';
        try {
            const data = await loadState();
            if (data) renderFavorites(data);
        } catch (error) {
            Swal.fire('No se pudieron abrir los favoritos', error.message, 'error');
        }
    });
    cartModalBody.addEventListener('click', async event => {
        const button = event.target.closest('.remove-cart'); if (!button) return;
        const data = await catalogRequest(`/catalogo/carrito/eliminar/${button.dataset.id}`); if (data) renderCart(data);
    });
    cartModalBody.addEventListener('change', event => {
    });
    cartModalBody.addEventListener('keydown', event => {
        if (!event.target.matches('#cardNumberDisplay')) return;
        const input = event.target;
        const key = event.key;
        if (/^\d$/.test(key)) {
            event.preventDefault();
            const actual = input.dataset.rawDigits || '';
            if (actual.length < 16) {
                setMaskedCardNumber(input, actual + key);
            }
            return;
        }
        if (key === 'Backspace' || key === 'Delete') {
            event.preventDefault();
            const actual = input.dataset.rawDigits || '';
            setMaskedCardNumber(input, actual.slice(0, -1));
            return;
        }
        if (!['Tab', 'ArrowLeft', 'ArrowRight', 'Home', 'End'].includes(key)) {
            event.preventDefault();
        }
    });
    cartModalBody.addEventListener('paste', event => {
        if (!event.target.matches('#cardNumberDisplay')) return;
        event.preventDefault();
        const digits = (event.clipboardData.getData('text') || '').replace(/\D/g, '').slice(0, 16);
        setMaskedCardNumber(event.target, digits);
    });
    cartModalBody.addEventListener('input', event => {
        if (event.target.matches('input[name="cvvTarjeta"]')) {
            event.target.value = event.target.value.replace(/\D/g, '').slice(0, 3);
        }
        if (event.target.matches('input[name="expiracionTarjeta"]')) {
            const digits = event.target.value.replace(/\D/g, '').slice(0, 4);
            event.target.value = digits.length > 2 ? `${digits.slice(0, 2)}/${digits.slice(2)}` : digits;
        }
    });
    cartModalBody.addEventListener('submit', async event => {
    });
    favoritesModalBody.addEventListener('click', async event => {
        const button = event.target.closest('.remove-favorite'); if (!button) return;
        const data = await catalogRequest(`/catalogo/favoritos/${button.dataset.id}`); if (!data) return;
        renderFavorites(data);
        const cardButton = document.querySelector(`.product-card[data-product-id="${button.dataset.id}"] .favorite-btn`);
        if (cardButton) { cardButton.classList.remove('is-active'); cardButton.querySelector('i').className = 'bi bi-heart'; }
    });

    productCards.forEach(card => {
        card.addEventListener('click', () => openProductDetail(card.dataset.productId));
        card.querySelector('.product-card__name')?.addEventListener('click', event => {
            event.preventDefault();
            openProductDetail(card.dataset.productId);
        });
    });

    document.querySelectorAll('.product-card__image').forEach(image => {
        image.addEventListener('error', () => {
            image.style.display = 'none';
            const wrapper = image.closest('.product-card__image-wrap');
            if (!wrapper.querySelector('.image-placeholder')) {
                const placeholder = document.createElement('div');
                placeholder.className = 'image-placeholder';
                placeholder.innerHTML = '<i class="bi bi-image"></i>';
                placeholder.style.cssText = 'font-size:96px;color:#4f46cf;line-height:1;';
                wrapper.appendChild(placeholder);
            }
        }, { once: true });
    });

    detailCarouselInner?.addEventListener('error', event => {
        if (event.target.matches('.detail-image')) {
            const item = event.target.closest('.carousel-item');
            item.innerHTML = imagePlaceholder();
        }
    }, true);

    applyFilters();

    function setMaskedCardNumber(input, digits) {
        const sanitized = (digits || '').replace(/\D/g, '').slice(0, 16);
        input.dataset.rawDigits = sanitized;
        const lastFour = sanitized.slice(-4);
        input.value = sanitized.length <= 4 ? lastFour : `**** **** **** ${lastFour}`;
        const hiddenLastFour = document.getElementById('cardLastFour');
        if (hiddenLastFour) hiddenLastFour.value = lastFour;
    }
});
