(() => {
let cajas=[];
let cajaSeleccionada='';
function notificarCaja(){cajaSeleccionada=el('cajaActiva').value;document.dispatchEvent(new Event('caja-actualizada'));}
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
 el('cerrarCaja').addEventListener('click',async()=>{ if(!el('cajaActiva').value) return; if(window.confirmarCambioCajaVenta && !window.confirmarCambioCajaVenta())return; if(!confirm('¿Cerrar la caja seleccionada? Ya no podrás registrar ventas en este turno.')) return; try{await api('/ventas/caja/'+el('cajaActiva').value+'/cerrar',{}); await cargar(); el('cajaMensaje').textContent='Caja cerrada.';}catch(e){error(e);} });
});
})();
