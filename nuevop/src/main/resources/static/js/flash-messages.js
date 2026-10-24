document.addEventListener('DOMContentLoaded', () => {
    if (typeof Swal === 'undefined') {
        return;
    }

    const source = document.querySelector('[data-flash-error], [data-flash-success], [data-flash-message]');
    if (!source) {
        return;
    }

    const {
        flashError,
        flashSuccess,
        flashMessage,
        flashErrorTitle,
        flashSuccessTitle,
        flashMessageTitle,
        flashMessageIcon
    } = source.dataset;

    if (flashError) {
        Swal.fire(flashErrorTitle || 'Error', flashError, 'error');
        return;
    }

    if (flashSuccess) {
        Swal.fire(flashSuccessTitle || 'Listo', flashSuccess, 'success');
        return;
    }

    if (flashMessage) {
        Swal.fire(flashMessageTitle || 'Mensaje', flashMessage, flashMessageIcon || 'info');
    }
});
