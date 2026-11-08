(() => {
let cajas=[];
let cajaSeleccionada='';
function notificarCaja(){cajaSeleccionada=el('cajaActiva').value;el('cerrarCaja').disabled=!cajaSeleccionada;document.dispatchEvent(new Event('caja-actualizada'));}
const el=id=>document.getElementById(id);
const uniqueByName=(items=[])=>{const seen=new Set();return items.filter(x=>{const key=String(x.nombre||'').trim().toLocaleLowerCase();if(seen.has(key))return false;seen.add(key);return true;});};
const options=(select,items,placeholder)=>{ select.replaceChildren(new Option(placeholder,''),...uniqueByName(items).map(x=>new Option(x.nombre,String(x.id)))); };
async function api(url,body) { const r=await fetch(url,body===undefined?{}:{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify(body)}); const d=await r.json(); if(!r.ok) throw Error(d.message||'No se pudo completar la operación'); return d; }
const error=e=>{el('cajaMensaje').textContent=e.message;const panel=el('configurarCaja');if(panel)panel.open=true;};
window.actualizarVendedorCaja=async()=>{
 const c=cajas.find(x=>String(x.id)===el('cajaActiva')?.value); const select=el('ventaVendedor');
 select.replaceChildren(); if(!c) { el('ventaCajaResumen').textContent='Abre una caja antes de vender.'; return; }
 el('ventaCajaResumen').textContent=`${c.tienda} · ${c.fecha} · ${c.turno} · Cajero: ${c.cajero} · Inicial: S/ ${Number(c.montoInicial).toFixed(2)}`;
 select.disabled=c.stand;
 if(c.stand) select.add(new Option(c.cajero,c.cajeroId));
 else { try { options(select,await api('/ventas/caja/personal/'+c.tiendaId),'Elegir vendedor'); } catch(e) { error(e); } }
};
async function cargar(){ const d=await api('/ventas/caja'); cajas=d.cajas; const previous=el('cajaActiva').value; const tiendasUnicas=uniqueByName(d.tiendas); options(el('cajaTienda'),tiendasUnicas,'Elegir tienda'); if(tiendasUnicas.length===1){el('cajaTienda').value=tiendasUnicas[0].id;el('cajaTienda').dispatchEvent(new Event('change'));} options(el('cajaActiva'),cajas.map(c=>({id:c.id,nombre:`${c.tienda} · ${c.turno} · ${c.cajero}`})),'Elegir caja abierta'); if(cajas.some(c=>String(c.id)===previous)) el('cajaActiva').value=previous; else if(cajas.length===1) el('cajaActiva').value=cajas[0].id; await window.actualizarVendedorCaja(); notificarCaja(); }
document.addEventListener('DOMContentLoaded',()=>{
 if(!el('cajaPanel')) return;
 cargar().catch(error);
 el('cajaTienda').addEventListener('change',async()=>{ options(el('cajaResponsable'),[],'Elegir responsable'); if(el('cajaTienda').value) try { const personal=await api('/ventas/caja/personal/'+el('cajaTienda').value); el('cajaMensaje').textContent=''; options(el('cajaResponsable'),personal,'Elegir responsable'); if(!personal.length) el('cajaMensaje').textContent='No hay trabajadores activos. Registra su nombre y DNI en el módulo Trabajadores y vuelve a seleccionar la tienda.'; } catch(e){error(e);} });
 el('cajaActiva').addEventListener('change',async()=>{if(window.confirmarCambioCajaVenta && !window.confirmarCambioCajaVenta()){el('cajaActiva').value=cajaSeleccionada;return;} await window.actualizarVendedorCaja();notificarCaja();});
 el('formCaja').addEventListener('submit',async e=>{ e.preventDefault(); const button=e.submitter; button.disabled=true; try{await api('/ventas/caja',{tiendaId:Number(el('cajaTienda').value),cajeroId:Number(el('cajaResponsable').value),turno:el('cajaTurno').value,montoInicial:el('cajaMonto').value}); el('cajaMensaje').textContent='Caja abierta correctamente.'; await cargar();}catch(e){error(e);}finally{button.disabled=false;} });
 el('cerrarCaja').addEventListener('click',async()=>{
  const id=el('cajaActiva').value;if(!id)return;
  if(window.confirmarCambioCajaVenta && !window.confirmarCambioCajaVenta())return;
  try {
   const r=await api('/ventas/caja/'+id+'/arqueo');
   const conteo=await Swal.fire({title:'Arqueo de caja',text:'Efectivo esperado: S/ '+Number(r.esperado).toFixed(2)+'. Cuenta el efectivo fisico e ingresa el importe.',input:'number',inputAttributes:{min:'0',step:'0.01'},showCancelButton:true,confirmButtonText:'Continuar'});
   if(!conteo.isConfirmed || conteo.value==='')return;
   let observacion='';
   if(Math.round(Number(conteo.value)*100)!==Math.round(Number(r.esperado)*100)) {
    const razon=await Swal.fire({title:'Explica la diferencia de caja',input:'text',inputAttributes:{maxlength:'250'},showCancelButton:true});
    if(!razon.isConfirmed)return;observacion=razon.value;
   }
   await api('/ventas/caja/'+id+'/cerrar',{contado:conteo.value,observacion});await cargar();el('cajaMensaje').textContent='Caja cerrada con arqueo registrado.';
  }catch(e){error(e);}
 });
 const movimiento=document.createElement('button');movimiento.type='button';movimiento.className='btn btn-outline-secondary ms-2';movimiento.textContent='Ingreso / egreso de efectivo';el('cerrarCaja').after(movimiento);
 movimiento.addEventListener('click',async()=>{
  const id=el('cajaActiva').value;if(!id){error(Error('Selecciona una caja'));return;}
  const tipo=await Swal.fire({title:'Movimiento de efectivo',input:'select',inputOptions:{INGRESO:'Ingreso',EGRESO:'Egreso / devolucion'},showCancelButton:true});if(!tipo.isConfirmed)return;
  const monto=await Swal.fire({title:'Monto en soles',input:'number',inputAttributes:{min:'0.01',step:'0.01'},showCancelButton:true});if(!monto.isConfirmed)return;
  const motivo=await Swal.fire({title:'Motivo del movimiento',input:'text',inputAttributes:{maxlength:'250'},showCancelButton:true});if(!motivo.isConfirmed)return;
  try{await api('/ventas/caja/'+id+'/movimientos',{tipo:tipo.value,monto:monto.value,motivo:motivo.value});el('cajaMensaje').textContent='Movimiento de efectivo registrado.';}catch(e){error(e);}
 });
});
})();
