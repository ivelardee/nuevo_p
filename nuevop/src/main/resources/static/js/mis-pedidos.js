document.querySelectorAll('form[action*="/cancelar"]').forEach(form => {
form.removeAttribute('onsubmit');
form.addEventListener('submit', async event => {
    event.preventDefault();
    const result = await Swal.fire({
        title: 'Cancelar pedido',
        text: 'El pedido pasara a estado cancelado y ya no sera preparado.',
        icon: 'warning',
        showCancelButton: true,
        confirmButtonText: 'Si, cancelar',
        cancelButtonText: 'Mantener pedido',
        confirmButtonColor: '#dc3545'
    });
    if (result.isConfirmed) {
        form.submit();
    }
});
});
