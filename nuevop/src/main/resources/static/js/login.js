// Toggle para mostrar/ocultar contraseña en login
function togglePassword() {
    const input = document.getElementById('inputClave');
    const icono = document.getElementById('iconoOjo');
    
    if (input.type === 'password') {
        input.type = 'text';
        icono.classList.replace('bi-eye-slash', 'bi-eye');
    } else {
        input.type = 'password';
        icono.classList.replace('bi-eye', 'bi-eye-slash');
    }
}
