(() => {
 const metodos=['EFECTIVO','YAPE','PLIN','TARJETA','TRANSFERENCIA'];
 const el=id=>document.getElementById(id);
 function centimos(valor) {
  if(valor==null || String(valor).trim()==='') return 0;
  if(!/^\d+(\.\d{1,2})?$/.test(String(valor))) throw Error('Usa importes positivos con hasta dos decimales.');
  const n=Math.round(Number(valor)*100); if(!Number.isSafeInteger(n) || n>999999999999)throw Error('Importe fuera de rango.'); return n;
 }
 window.pagoMixtoLeer=total=>{
  const pagos=metodos.map(m=>({metodo:m,monto:el('mixto'+m)?.value||''})).filter(p=>centimos(p.monto)>0);
  if(pagos.length<2)throw Error('Para pago mixto registra al menos dos medios.');
  if(pagos.reduce((s,p)=>s+centimos(p.monto),0)!==Math.round(total*100))throw Error('Los aportes deben sumar exactamente S/ '+Number(total).toFixed(2));
  for(const p of pagos) {
   p.referencia=el('ref'+p.metodo)?.value?.trim()||null;
   if(p.metodo==='EFECTIVO') {
    p.recibido=el('mixtoRecibido')?.value||p.monto;
    if(centimos(p.recibido)<centimos(p.monto))throw Error('El efectivo recibido es insuficiente.');
   }
  } return pagos;
 };
 window.pagoMixtoActualizar=total=>{
  if(!el('pagoMixtoBox'))return;
  const mixto=el('metodoPagoVenta')?.value==='MIXTO'; el('pagoMixtoBox').hidden=!mixto;
  if(!mixto)return;
  try {
   const suma=metodos.reduce((s,m)=>s+centimos(el('mixto'+m)?.value),0);
   const efectivo=centimos(el('mixtoEFECTIVO')?.value),recibido=centimos(el('mixtoRecibido')?.value||el('mixtoEFECTIVO')?.value);
   el('mixtoResumen').textContent='Registrado: S/ '+(suma/100).toFixed(2)+' ? Pendiente: S/ '+((Math.round(total*100)-suma)/100).toFixed(2)+' ? Vuelto: S/ '+(Math.max(0,recibido-efectivo)/100).toFixed(2);
  }catch(e){el('mixtoResumen').textContent=e.message;}
 };
 document.addEventListener('input',e=>{if(e.target.matches('[data-mixto], #mixtoRecibido'))window.pagoMixtoActualizar(typeof obtenerMontoCobrarHoy==='function'?obtenerMontoCobrarHoy():0);});
 document.addEventListener('DOMContentLoaded',()=>window.pagoMixtoActualizar(typeof obtenerMontoCobrarHoy==='function'?obtenerMontoCobrarHoy():0));
})();
