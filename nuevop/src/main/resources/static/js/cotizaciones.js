let productosCotizacion = [];
function agregarProductoCotizacion(){const s=document.getElementById('cotProducto'),o=s.options[s.selectedIndex],c=Number(document.getElementById('cotCantidad').value);if(!s.value||c<1)return Swal.fire('Datos incompletos','Selecciona un producto y cantidad válida.','warning');const id=Number(s.value),e=productosCotizacion.find(p=>p.id===id);if(e)e.cantidad+=c;else productosCotizacion.push({id,nombre:o.dataset.nombre,precio:Number(o.dataset.precio),cantidad:c});renderProductosCotizacion()}
function renderProductosCotizacion(){document.getElementById('cotProductosBody').innerHTML=productosCotizacion.map((p,i)=>`<tr><td>${p.nombre}</td><td><input type="number" min="1" class="form-control form-control-sm rounded-0 cot-cantidad" value="${p.cantidad}" data-index="${i}"></td><td class="fw-semibold">S/ ${p.precio.toFixed(2)}</td><td>S/ ${(p.cantidad*p.precio).toFixed(2)}</td><td><button type="button" class="btn btn-sm btn-outline-danger rounded-0 cot-quitar" data-index="${i}"><i class="bi bi-trash"></i></button></td></tr>`).join('');document.getElementById('cotTotal').textContent=`S/ ${productosCotizacion.reduce((s,p)=>s+p.cantidad*p.precio,0).toFixed(2)}`}
function cambiarCantidad(i,v){productosCotizacion[i].cantidad=Math.max(1,Math.floor(Number(v)||1));renderProductosCotizacion()}
async function buscarClienteCotizacion(){
    const documento=document.getElementById('cotDocumento').value.trim();
    if(!documento)return;
    const nombreInput=document.getElementById('cotNombre');
    const data=await(await fetch(`/ventas/buscar-cliente/${encodeURIComponent(documento)}`)).json();
    const nombre=data.nombre_completo||data.nombreCompleto||data.razon_social||data.nombre_o_razon_social||
        [data.nombres,data.apellidos,data.apellido_paterno,data.apellido_materno].filter(Boolean).join(' ');
    if(nombre) {
        nombreInput.value=nombre.replace(/\s+/g,' ').trim();
        return;
    }
    const registrado=await(await fetch(`/ventas/cliente/${encodeURIComponent(documento)}`)).json();
    if(registrado.existe) nombreInput.value=registrado.nombre;
    else Swal.fire('Cliente no encontrado','Ingresa el nombre completo manualmente.','info');
}
async function guardarCotizacion(){if(!productosCotizacion.length)return Swal.fire('Sin productos','Agrega al menos un producto.','warning');const b=document.getElementById('btnGuardarCotizacion');b.disabled=true;const x=await(await fetch('/cotizaciones/guardar',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({documentoCliente:cotDocumento.value,nombreCliente:cotNombre.value,fechaVencimiento:cotVencimiento.value,observacion:cotObservacion.value,productos:productosCotizacion})})).json();b.disabled=false;if(x.status==='success'){await Swal.fire('Cotización guardada',x.numero,'success');location.reload()}else Swal.fire('Error',x.message,'error')}
function verCotizacion(id){window.open(`/cotizaciones/pdf/${id}`,'_blank')}
async function enviarCotizacion(id){const {value:correo}=await Swal.fire({title:'Enviar cotización',input:'email',inputLabel:'Correo de destino',showCancelButton:true,confirmButtonText:'Enviar'});if(!correo)return;Swal.fire({title:'Enviando cotización...',text:'Espera mientras confirmamos el envío.',allowOutsideClick:false,allowEscapeKey:false,showConfirmButton:false,didOpen:()=>Swal.showLoading()});try{const response=await fetch(`/cotizaciones/enviar/${id}`,{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({correo})});const x=await response.json();Swal.fire(x.status==='success'?'Enviado':'No se pudo enviar',x.status==='success'?'La cotización fue enviada.':x.message,x.status==='success'?'success':'error')}catch(error){Swal.fire('No se pudo enviar','Verifica la conexión e intenta nuevamente.','error')}}
async function eliminarCotizacion(id){const c=await Swal.fire({title:'¿Eliminar cotización?',icon:'warning',showCancelButton:true,confirmButtonText:'Eliminar'});if(!c.isConfirmed)return;const x=await(await fetch(`/cotizaciones/eliminar/${id}`,{method:'POST'})).json();if(x.status==='success')location.reload();else Swal.fire('Error',x.message,'error')}
function filtrarTabla(){const q=document.getElementById('buscarCotizacion').value.toLowerCase();document.querySelectorAll('#tablaCotizaciones tbody tr').forEach(r=>r.style.display=r.textContent.toLowerCase().includes(q)?'':'none')}
document.addEventListener('change',event=>{if(event.target.matches('.cot-cantidad'))cambiarCantidad(Number(event.target.dataset.index),event.target.value)});
document.addEventListener('click',event=>{const button=event.target.closest('.cot-quitar');if(button){productosCotizacion.splice(Number(button.dataset.index),1);renderProductosCotizacion()}});
