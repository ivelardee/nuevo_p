document.querySelector('#uploadForm')?.addEventListener('submit', function(event) {
 const file = document.querySelector('#video').files[0];
 const status = document.querySelector('#uploadStatus');
 if (!file || file.size > 30 * 1024 * 1024 || !['video/mp4', 'video/webm'].includes(file.type)) {
 event.preventDefault(); status.textContent = 'Selecciona un video MP4 o WebM de hasta 30 MB.'; return;
 }
 document.querySelector('#uploadButton').disabled = true;
 status.textContent = 'Subiendo video… Mantén esta página abierta hasta terminar.';
});
document.querySelectorAll('.delete-video').forEach(form => form.addEventListener('submit', event => {
 if (!confirm('¿Eliminar este video de la página de inicio?')) event.preventDefault();
}));
