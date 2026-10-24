async function solicitarContacto(cuotaId, canal) {
    const esCorreo = canal === 'correo';
    const resultado = await Swal.fire({
        icon: 'info',
        title: esCorreo ? 'Registrar correo' : 'Registrar celular',
        text: `El cliente no tiene ${esCorreo ? 'correo' : 'celular'} registrado. Ingresalo para continuar.`,
        input: esCorreo ? 'email' : 'tel',
        inputPlaceholder: esCorreo ? 'cliente@correo.com' : '987654321',
        inputAttributes: esCorreo
            ? { maxlength: '254', autocomplete: 'email' }
            : { maxlength: '12', inputmode: 'numeric', autocomplete: 'tel' },
        showCancelButton: true,
        confirmButtonText: 'Guardar y continuar',
        cancelButtonText: 'Cancelar',
        confirmButtonColor: '#198754',
        inputValidator: value => {
            const dato = value?.trim() || '';
            if (!dato) return 'Este dato es obligatorio.';
            if (esCorreo && !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(dato)) return 'Ingresa un correo valido.';
            const numero = dato.replace(/\D/g, '').replace(/^51(?=9\d{8}$)/, '');
            if (!esCorreo && !/^9\d{8}$/.test(numero)) return 'Ingresa un celular peruano de 9 digitos que empiece con 9.';
        }
    });
    if (!resultado.isConfirmed) return null;

    const response = await fetch(`/cobranza/cuotas/${cuotaId}/contacto`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ canal, valor: resultado.value.trim() })
    });
    const data = await response.json();
    if (!response.ok) {
        await Swal.fire('Dato no valido', data.message, 'error');
        return null;
    }
    return data;
}

async function enviarCorreoCobranza(button) {
    if (button.dataset.tieneContacto !== 'true') {
        const contacto = await solicitarContacto(button.dataset.cuotaId, 'correo');
        if (!contacto) return;
        button.dataset.tieneContacto = 'true';
    }
    button.disabled = true;
    try {
        Swal.fire({title:'Enviando correo...',text:'Espera mientras confirmamos el envio.',allowOutsideClick:false,allowEscapeKey:false,showConfirmButton:false,didOpen:()=>Swal.showLoading()});
        const response = await fetch(`/cobranza/cuotas/${button.dataset.cuotaId}/correo`, { method: 'POST' });
        const result = await response.json();
        await Swal.fire({
            icon: response.ok ? 'success' : 'error',
            title: response.ok ? 'Correo enviado' : 'No se pudo enviar',
            text: result.message
        });
    } catch (error) {
        await Swal.fire('No se pudo enviar', 'Verifica la conexion e intenta nuevamente.', 'error');
    } finally {
        button.disabled = false;
    }
}

document.querySelectorAll('.btn-enviar-cobranza').forEach(button => {
    button.addEventListener('click', async () => {
        const confirmacion = await Swal.fire({
            icon: 'question',
            title: 'Enviar recordatorio',
            text: 'Se enviara una notificacion de cobranza al correo del cliente.',
            showCancelButton: true,
            confirmButtonText: 'Enviar correo',
            cancelButtonText: 'Cancelar',
            confirmButtonColor: '#198754'
        });
        if (!confirmacion.isConfirmed) return;
        await enviarCorreoCobranza(button);
    });
});

document.querySelectorAll('.btn-enviar-whatsapp').forEach(button => {
    button.addEventListener('click', async () => {
        let url = button.dataset.whatsappUrl;
        if (!url) {
            const contacto = await solicitarContacto(button.dataset.cuotaId, 'whatsapp');
            if (!contacto) return;
            url = contacto.whatsappUrl;
            button.dataset.whatsappUrl = url;
        }
        window.open(url, '_blank', 'noopener,noreferrer');
    });
});
