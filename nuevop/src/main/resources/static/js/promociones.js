document.addEventListener('DOMContentLoaded', () => {
    const modal = document.getElementById('modalCupon');
    if (!modal) return;
    const rows = [...modal.querySelectorAll('.cupon-producto')];
    const hidden = document.getElementById('cuponProductosIds');
    const error = document.getElementById('cuponProductosError');
    function actualizarSeleccion() {
        const selected = rows.map(row => row.querySelector('input')).filter(input => input.checked);
        hidden.value = selected.map(input => input.value).join(',');
        document.getElementById('cuponProductosResumen').textContent = `${selected.length} producto(s) seleccionado(s)`;
        error.hidden = selected.length > 0;
        return selected.length > 0;
    }
    rows.forEach(row => row.querySelector('input').addEventListener('change', actualizarSeleccion));
    document.getElementById('buscarProductoCupon').addEventListener('input', event => {
        const normalizar = text => text.normalize('NFD').replace(/[\u0300-\u036f]/g, '').toLowerCase();
        const query = normalizar(event.target.value.trim());
        rows.forEach(row => row.classList.toggle('d-none', !normalizar(row.textContent).includes(query)));
    });
    modal.querySelector('form').addEventListener('submit', event => {
        if (!actualizarSeleccion()) {
            event.preventDefault();
            document.getElementById('buscarProductoCupon').focus();
        }
    });
});

function toggleAlcance(){
    const producto=document.getElementById('promoAlcance').value==='PRODUCTO';
    document.getElementById('promoProductoBox').style.display=producto?'block':'none';
    document.getElementById('promoCategoriaBox').style.display=producto?'none':'block';
    document.getElementById('promoProducto').required=producto;
    document.getElementById('promoCategoria').required=!producto;
}
function nuevaPromocion(){
    document.getElementById('promoTitulo').textContent='Nueva promocion';
    document.getElementById('promoId').value='';
    document.getElementById('promoActivo').value='true';
    document.getElementById('promoNombre').value='';
    document.getElementById('promoPorcentaje').value='';
    document.getElementById('promoAlcance').value='PRODUCTO';
    document.getElementById('promoProducto').value='';
    document.getElementById('promoCategoria').value='';
    document.getElementById('promoPeriodo').value='DIARIO';
    document.getElementById('promoInicio').value=new Date().toLocaleDateString('en-CA',{timeZone:'America/Lima'});
    document.getElementById('promoFin').value=document.getElementById('promoInicio').value;
    document.getElementById('promoFin').min=document.getElementById('promoInicio').value;
    toggleAlcance();
}
function editarPromocion(btn){
    document.getElementById('promoTitulo').textContent='Editar promocion';
    document.getElementById('promoId').value=btn.dataset.id;
    document.getElementById('promoActivo').value=btn.dataset.activo;
    document.getElementById('promoNombre').value=btn.dataset.nombre;
    document.getElementById('promoPorcentaje').value=btn.dataset.porcentaje;
    document.getElementById('promoAlcance').value=btn.dataset.alcance;
    document.getElementById('promoProducto').value=btn.dataset.producto;
    document.getElementById('promoCategoria').value=btn.dataset.categoria;
    document.getElementById('promoPeriodo').value=btn.dataset.periodo;
    document.getElementById('promoInicio').value=btn.dataset.inicio;
    document.getElementById('promoFin').value=btn.dataset.fin;
    document.getElementById('promoFin').min=btn.dataset.inicio;
    toggleAlcance();
}
document.addEventListener('DOMContentLoaded',toggleAlcance);

document.addEventListener('DOMContentLoaded',()=>{
 const inicio=document.getElementById('promoInicio'),fin=document.getElementById('promoFin'),periodo=document.getElementById('promoPeriodo');
 function sugerirFin(){ fin.min=inicio.value; if(!inicio.value || periodo.value==='PERSONALIZADO')return;const d=new Date(inicio.value+'T12:00:00Z');if(periodo.value==='SEMANAL')d.setUTCDate(d.getUTCDate()+6);fin.value=d.toISOString().slice(0,10); }
 inicio.addEventListener('change',sugerirFin);periodo.addEventListener('change',sugerirFin);fin.addEventListener('change',()=>{periodo.value='PERSONALIZADO';});
});
