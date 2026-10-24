let compraDetalles = [];

function limpiarProveedor() {
    document.getElementById('tituloProveedor').textContent = 'Nuevo proveedor';
    ['proveedorId','proveedorDocumento','proveedorRazon','proveedorTelefono','proveedorCorreo','proveedorDireccion'].forEach(id => document.getElementById(id).value = '');
    document.getElementById('proveedorActivo').value = 'true';
}
function editarProveedor(b) {
    document.getElementById('tituloProveedor').textContent = 'Editar proveedor';
    document.getElementById('proveedorId').value=b.dataset.id; document.getElementById('proveedorDocumento').value=b.dataset.documento;
    document.getElementById('proveedorRazon').value=b.dataset.razon; document.getElementById('proveedorTelefono').value=b.dataset.telefono||'';
    document.getElementById('proveedorCorreo').value=b.dataset.correo||''; document.getElementById('proveedorDireccion').value=b.dataset.direccion||'';
    document.getElementById('proveedorActivo').value=b.dataset.activo;
}
async function buscarDocumentoProveedor(){
    const documento=document.getElementById('proveedorDocumento').value.trim();
    if(!/^\d{8}$|^\d{11}$/.test(documento)){Swal.fire('Documento invalido','Ingrese un DNI de 8 digitos o RUC de 11 digitos.','warning');return;}
    const btn=document.getElementById('btnBuscarProveedor');btn.disabled=true;btn.innerHTML='<span class="spinner-border spinner-border-sm"></span>';
    try{
        const r=await fetch(`/proveedores/buscar-documento/${documento}`),data=await r.json();
        if(!r.ok||data.error)throw new Error(data.mensaje||'No se encontro el documento.');
        const nombre=data.nombre_completo||data.nombreCompleto||data.razon_social||data.razonSocial||data.razon_social_completa||data.nombre_o_razon_social||data.nombreORazonSocial||data.nombre;
        const direccion=data.direccion||data.direccion_completa||data.domicilio_fiscal;
        if(nombre)document.getElementById('proveedorRazon').value=nombre;
        if(direccion)document.getElementById('proveedorDireccion').value=direccion;
        Swal.fire('Documento encontrado',nombre||'Datos consultados correctamente.','success');
    }catch(e){Swal.fire('No se pudo consultar',e.message,'error');}
    finally{btn.disabled=false;btn.innerHTML='<i class="bi bi-search"></i>';}
}
function limpiarCompra(){ compraDetalles=[]; document.getElementById('compraProveedor').value=''; document.getElementById('compraComprobante').value=''; filtrarProductosProveedor(); renderCompra(); }
function filtrarProductosProveedor(){
    const proveedorId=document.getElementById('compraProveedor').value, select=document.getElementById('compraProducto');
    select.value=''; select.disabled=!proveedorId;
    Array.from(select.options).forEach((opcion,i)=>{if(i===0){opcion.textContent=proveedorId?'Seleccione...':'Seleccione primero un proveedor...';return;} opcion.hidden=opcion.dataset.proveedorId!==proveedorId;});
}
function agregarDetalleCompra(){
    const s=document.getElementById('compraProducto'), productoId=Number(s.value), cantidad=Number(document.getElementById('compraCantidad').value), costoUnitario=Number(document.getElementById('compraCosto').value);
    const lote=document.getElementById('compraLote').value.trim(), fechaVencimiento=document.getElementById('compraVencimiento').value;
    if(!lote || !fechaVencimiento){Swal.fire('Datos incompletos','Ingrese lote y vencimiento.','warning');return;}
    if(!productoId||!Number.isInteger(cantidad)||cantidad<=0||costoUnitario<=0){Swal.fire('Datos incompletos','Ingrese producto, cantidad y costo validos.','warning');return;}
    if(compraDetalles.some(d=>d.productoId===productoId)){Swal.fire('Producto repetido','El producto ya fue agregado.','warning');return;}
    compraDetalles.push({productoId,nombre:s.options[s.selectedIndex].text,cantidad,costoUnitario,lote,fechaVencimiento}); s.value=''; document.getElementById('compraCantidad').value=''; document.getElementById('compraCosto').value=''; renderCompra();
}
function quitarDetalleCompra(i){compraDetalles.splice(i,1);renderCompra();}
function renderCompra(){
    document.getElementById('detallesCompra').innerHTML=compraDetalles.length?compraDetalles.map((d,i)=>`<tr><td>${escaparCompra(d.nombre)}<small class="d-block">Lote: ${escaparCompra(d.lote)} · Vence: ${escaparCompra(d.fechaVencimiento)}</small></td><td class="text-center">${d.cantidad}</td><td class="text-end">S/ ${d.costoUnitario.toFixed(2)}</td><td class="text-end">S/ ${(d.cantidad*d.costoUnitario).toFixed(2)}</td><td><button type="button" class="btn btn-sm btn-outline-danger quitar-detalle-compra" data-index="${i}"><i class="bi bi-x"></i></button></td></tr>`).join(''):'<tr><td colspan="5" class="text-center text-muted">Agregue productos.</td></tr>';
    document.getElementById('totalCompra').textContent=`S/ ${compraDetalles.reduce((s,d)=>s+d.cantidad*d.costoUnitario,0).toFixed(2)}`;
}
async function registrarCompra(){
    const proveedorId=Number(document.getElementById('compraProveedor').value), numeroComprobante=document.getElementById('compraComprobante').value.trim();
    if(!proveedorId||!numeroComprobante||!compraDetalles.length){Swal.fire('Datos incompletos','Seleccione proveedor, comprobante y productos.','warning');return;}
    const btn=document.getElementById('btnRegistrarCompra');btn.disabled=true;
    try{const r=await fetch('/proveedores/compras',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({proveedorId,numeroComprobante,detalles:compraDetalles})});const x=await r.json();if(!r.ok)throw new Error(x.message);await Swal.fire('Compra registrada',`Stock actualizado. Total: S/ ${Number(x.total).toFixed(2)}`,'success');location.reload();}catch(e){Swal.fire('Error',e.message||'No se pudo registrar la compra.','error');btn.disabled=false;}
}
document.addEventListener('submit',e=>{if(e.target.classList.contains('form-eliminar-proveedor')){e.preventDefault();Swal.fire({title:'Eliminar proveedor',icon:'warning',showCancelButton:true,confirmButtonText:'Eliminar'}).then(r=>{if(r.isConfirmed)e.target.submit();});}});
document.addEventListener('click',e=>{const button=e.target.closest('.quitar-detalle-compra');if(button)quitarDetalleCompra(Number(button.dataset.index));});
document.addEventListener('DOMContentLoaded',()=>{document.getElementById('compraProveedor').addEventListener('change',filtrarProductosProveedor);filtrarProductosProveedor();renderCompra();});

function escaparCompra(v){const e=document.createElement('span');e.textContent=v??'';return e.innerHTML;}
