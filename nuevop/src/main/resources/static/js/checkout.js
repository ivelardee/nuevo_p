document.addEventListener('DOMContentLoaded', () => {
    if (document.body.dataset.checkoutPrimary) {
        document.body.style.setProperty('--checkout-primary', document.body.dataset.checkoutPrimary);
    }
    if (document.body.dataset.checkoutAccent) {
        document.body.style.setProperty('--checkout-accent', document.body.dataset.checkoutAccent);
    }

    const form = document.getElementById('checkoutForm');
    const address = document.getElementById('checkoutAddress');
    const deliveryHelp = document.getElementById('deliveryHelp');

    function updateDeliveryView() {
        const selectedDelivery = form.querySelector('input[name="tipoEntrega"]:checked');
        const isDelivery = selectedDelivery?.value === 'DELIVERY';
        form.querySelectorAll('.delivery-pill').forEach(pill => pill.classList.remove('delivery-pill--selected'));
        selectedDelivery?.closest('.delivery-pill')?.classList.add('delivery-pill--selected');

        address.required = isDelivery;
        address.disabled = !isDelivery;
        address.placeholder = isDelivery ? 'CALLE 28 DE JULIO 221' : 'Recojo en tienda';
        if (!isDelivery) {
            address.value = '';
        }
        deliveryHelp.innerHTML = isDelivery
            ? '<i class="bi bi-truck"></i> Esta direccion se usara para enviar tu pedido'
            : '<i class="bi bi-shop"></i> Tu pedido quedara listo para recojo en tienda';
    }

    form.addEventListener('change', event => {
        if (event.target.matches('input[name="tipoEntrega"]')) updateDeliveryView();
    });

    form.addEventListener('submit', async event => {
        event.preventDefault();
        if (!form.reportValidity()) return;

        const button = form.querySelector('button[type="submit"]');
        if (button.disabled) return;
        button.disabled = true;
        const originalLabel = button.innerHTML;
        button.textContent = 'Preparando tu pago…';
        try {
            const response = await fetch('/catalogo/pedido', {
                method: 'POST',
                headers: {
                    'Accept': 'application/json',
                    'X-Requested-With': 'XMLHttpRequest'
                },
                credentials: 'same-origin',
                body: new FormData(form)
            });
            const contentType = response.headers.get('content-type') || '';
            if (response.redirected || response.status === 401) {
                window.location.href = '/login?redirect=/checkout';
                return;
            }
            if (!contentType.includes('application/json')) {
                throw new Error('No se pudo preparar el pago. Revisa Mis pedidos antes de volver a intentarlo.');
            }
            const data = await response.json();
            if (response.status === 401 || data.status === 'login_required') {
                window.location.href = '/login?redirect=/checkout';
                return;
            }
            if (!response.ok) {
                throw new Error(data.message || 'No se pudo registrar el pedido.');
            }
            const pedidoId = data.pedidoId || data.id;
            if (!pedidoId) {
                throw new Error(data.message || 'El servidor no confirmo el numero del pedido.');
            }
            if (data.pagoUrl === `/mis-pedidos/${pedidoId}/mercadopago`) { window.location.href = data.pagoUrl; return; }
            throw new Error('El pedido fue registrado, pero no se pudo abrir la pasarela. Retoma el pago desde Mis pedidos.');
        } catch (error) {
            Swal.fire('No se pudo enviar', error.message, 'error');
        } finally {
            button.disabled = false;
            button.innerHTML = originalLabel;
        }
    });

    updateDeliveryView();
});
