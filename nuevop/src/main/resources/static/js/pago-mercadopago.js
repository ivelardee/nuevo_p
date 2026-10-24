(() => {
    'use strict';
    const $ = id => document.getElementById(id);
    if (document.body.dataset.paymentPrimary) document.body.style.setProperty('--payment-primary', document.body.dataset.paymentPrimary);
    let pedidoId = document.body.dataset.pedidoId;
    let base = pedidoId ? `/mis-pedidos/${pedidoId}/mercadopago` : null;
    let state, mp, brick, timer, busy = false;
    const descriptions = {
        CREADO: 'Elige tarjeta o Yape para completar tu pago.',
        EN_PROCESO: 'Estamos verificando el pago. No vuelvas a enviarlo; el estado se actualizará automáticamente.',
        APROBADO: 'Pago aprobado. Tu pedido fue confirmado y está listo para su preparación.',
        RECHAZADO: 'El pago no fue aprobado. Puedes iniciar un nuevo intento.',
        REVISION: 'La respuesta necesita revisión. No se ha confirmado el pago.'
    };
    async function api(action, body) {
        const response = await fetch(`${base}/${action}`, {
            method: 'POST', credentials: 'same-origin',
            headers: { 'Content-Type': 'application/json', 'Accept': 'application/json', 'X-MP-CSRF': document.body.dataset.csrf },
            body: JSON.stringify(body || {})
        });
        if (response.redirected || !(response.headers.get('content-type') || '').includes('application/json')) throw new Error('Tu sesión terminó. Inicia sesión y vuelve a Mis pedidos.');
        const result = await response.json();
        if (!response.ok) throw new Error(result.message || 'No se pudo completar la consulta. Intenta consultar el estado.');
        return result;
    }
    function showError(error) { $('error').textContent = error.message || 'No se pudo completar el pago.'; $('error').hidden = false; }
    async function render(value) {
        state = value;
        clearTimeout(timer);
        $('amount').textContent = new Intl.NumberFormat('es-PE', { style: 'currency', currency: 'PEN' }).format(value.importe);
        $('status').textContent = value.cancelado ? 'Pedido cancelado. No se puede iniciar otro pago.' : descriptions[value.estado] || 'Consultando pago…';
        $('status').setAttribute('data-state', value.estado);
        const approved = value.estado === 'APROBADO';
        $('paymentTitle').textContent = approved ? '¡Gracias por tu compra!' : 'Elige cómo pagar';
        $('deliveryStep').setAttribute('class', 'complete');
        $('paymentStep').setAttribute('class', approved ? 'complete' : 'active');
        $('confirmationStep').setAttribute('class', approved ? 'active' : '');
        const ready = value.estado === 'CREADO' && !value.cancelado;
        $('paymentControls').hidden = !ready;
        if ($('finishOrder')) $('finishOrder').hidden = value.estado !== 'APROBADO';
        $('retry').hidden = value.estado !== 'RECHAZADO' || value.cancelado;
        if (value.estado === 'EN_PROCESO') timer = setTimeout(refresh, 31000);
        if (!ready && brick) { await brick.unmount(); brick = null; }
        if (ready && !brick) {
            if (!window.MercadoPago) throw new Error('No se pudo cargar Mercado Pago. Revisa tu conexión y recarga la página.');
            mp ||= new MercadoPago(value.publicKey, { locale: 'es-PE' });
            brick = await mp.bricks().create('cardPayment', 'cardPaymentBrick_container', {
                initialization: { amount: Number(value.importe) },
                customization: { paymentMethods: { maxInstallments: 1, types: { included: ['credit_card', 'debit_card'] } } },
                callbacks: {
                    onReady: () => {},
                    onError: () => showError(new Error('Revisa los datos de la tarjeta o recarga el formulario.')),
                    onSubmit: async (form, additional) => {
                        if (busy || state.estado !== 'CREADO') return;
                        // El SDK envía únicamente un token; Natural Time nunca recibe el número ni el CVV.
                        await perform('tarjeta', {
                            token: form.token, metodo: form.payment_method_id, tipo: additional?.paymentTypeId,
                            email: form.payer?.email, documentoTipo: form.payer?.identification?.type,
                            documentoNumero: form.payer?.identification?.number
                        });
                    }
                }
            });
        }
    }
    function disable(value) {
        busy = value;
        $('cardPanel').inert = value;
        $('yapeForm').inert = value;
        ['refresh', 'retry', 'payYape', 'cardTab', 'yapeTab'].forEach(id => $(id).disabled = value);
    }
    async function perform(action, body) {
        if (busy) return;
        disable(true); $('error').hidden = true;
        try { await render(await api(action, body)); }
        catch (error) {
            showError(error);
            // Ante una respuesta incierta, recuperar el mismo intento; nunca crear otro pago automáticamente.
            try { await render(await api(state ? 'actualizar' : 'iniciar')); }
            catch (_) {
                $('paymentControls').hidden = true;
                timer = setTimeout(refresh, 31000);
            }
        } finally { disable(false); }
    }
    async function refresh() { await perform(state ? 'actualizar' : 'iniciar'); }
    $('refresh').addEventListener('click', refresh);
    $('retry').addEventListener('click', () => perform('reintentar'));
    function tab(yape) {
        $('cardPanel').hidden = yape; $('yapeForm').hidden = !yape;
        $('cardTab').setAttribute('aria-pressed', String(!yape)); $('yapeTab').setAttribute('aria-pressed', String(yape));
    }
    $('cardTab').addEventListener('click', () => tab(false));
    $('yapeTab').addEventListener('click', () => tab(true));
    $('yapeForm').addEventListener('submit', async event => {
        event.preventDefault();
        if (busy || state?.estado !== 'CREADO' || !$('yapeForm').reportValidity()) return;
        disable(true); $('error').hidden = true;
        try {
            const result = await mp.yape({ phoneNumber: $('phone').value, otp: $('otp').value }).create();
            if (!result?.id) throw new Error('Token de Yape inválido');
            $('otp').value = '';
            disable(false);
            await perform('yape', { token: result.id, celular: $('phone').value, email: $('email').value });
        } catch (_) { showError(new Error('No se pudo generar el token de Yape. Revisa el celular y el código de aprobación.')); }
        finally { $('otp').value = ''; disable(false); }
    });
    window.addEventListener('pagehide', () => clearTimeout(timer));
    const deliveryForm = $('deliveryForm');
    if (deliveryForm) {
        const updateDeliverySummary = () => {
            const delivery = $('deliveryType').value === 'DELIVERY';
            $('summaryDelivery').textContent = delivery ? 'Envío a domicilio' : 'Recojo en tienda';
            $('summaryAddress').textContent = delivery
                ? ($('deliveryAddress').value.trim() || 'Confirma tu dirección para continuar.')
                : 'Retira tu pedido cuando esté listo.';
        };
        $('deliveryType').addEventListener('change', () => {
            const delivery = $('deliveryType').value === 'DELIVERY';
            $('addressLabel').hidden = !delivery;
            $('deliveryAddress').disabled = !delivery;
            $('deliveryAddress').required = delivery;
            updateDeliverySummary();
        });
        $('deliveryAddress').addEventListener('input', updateDeliverySummary);
        deliveryForm.addEventListener('submit', async event => {
            event.preventDefault();
            if (busy || !deliveryForm.reportValidity()) return;
            disable(true); $('continuePayment').disabled = true; $('error').hidden = true;
            try {
                const response = await fetch('/catalogo/pedido', {
                    method: 'POST', credentials: 'same-origin',
                    headers: { 'Accept': 'application/json', 'X-Requested-With': 'XMLHttpRequest' },
                    body: new FormData(deliveryForm)
                });
                if (response.redirected || response.status === 401) {
                    window.location.href = '/login?redirect=/checkout'; return;
                }
                if (!(response.headers.get('content-type') || '').includes('application/json'))
                    throw new Error('No se pudo confirmar el pedido. Revisa Mis pedidos antes de volver a intentarlo.');
                const result = await response.json();
                if (!response.ok) throw new Error(result.message || 'No se pudo preparar tu pedido.');
                pedidoId = result.pedidoId;
                if (!pedidoId || result.pagoUrl !== `/mis-pedidos/${pedidoId}/mercadopago`)
                    throw new Error('Retoma el pago desde Mis pedidos.');
                base = result.pagoUrl;
                deliveryForm.hidden = true; $('refresh').hidden = false;
                $('orderLabel').textContent = `Pedido #${pedidoId}`;
                window.history.replaceState(null, '', base);
                disable(false);
                await perform('iniciar');
            } catch (error) { showError(error); }
            finally { disable(false); $('continuePayment').disabled = false; }
        });
    }
    if (base) perform('iniciar');
})();
