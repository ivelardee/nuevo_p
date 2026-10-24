document.addEventListener('DOMContentLoaded', () => {
    const page = document.querySelector('[data-flash-error], [data-flash-success]');

    if (!page || typeof Swal === 'undefined') {
        return;
    }

    const { flashError, flashSuccess } = page.dataset;

    if (flashError) {
        Swal.fire('Error', flashError, 'error');
        return;
    }

    if (flashSuccess) {
        Swal.fire('Listo', flashSuccess, 'success');
    }
});

document.querySelectorAll('.form-notificar-pedido').forEach(form => {
    form.addEventListener('submit', () => {
        const boton = form.querySelector('button');
        if (boton) {
            boton.disabled = true;
            boton.innerHTML = '<span class="spinner-border spinner-border-sm me-1"></span>Enviando...';
        }
        Swal.fire({title:'Enviando correo...',text:'Estamos notificando al cliente que su pedido esta listo.',allowOutsideClick:false,allowEscapeKey:false,showConfirmButton:false,didOpen:()=>Swal.showLoading()});
    });
});
