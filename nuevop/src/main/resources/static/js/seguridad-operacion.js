(() => {
 const token=()=>document.querySelector('meta[name="app-csrf"]')?.content;
 const inseguro=metodo=>!['GET','HEAD','OPTIONS'].includes(String(metodo||'GET').toUpperCase());
 const originalFetch=window.fetch.bind(window);
 window.fetch=(input,init={})=>{
  const esRequest=typeof Request!=='undefined' && input instanceof Request;
  const url=new URL(esRequest?input.url:String(input),location.href);
  if(url.origin===location.origin && inseguro(init.method || (esRequest?input.method:undefined)) && token()) {
   init={...init,headers:new Headers(init.headers || (esRequest?input.headers:undefined))};init.headers.set('X-CSRF-TOKEN',token());
  } return originalFetch(input,init);
 };
 function proteger(form){if(String(form.method).toUpperCase()!=='POST' || new URL(form.action||location.href,location.href).origin!==location.origin)return;
  let input=form.querySelector('input[name="_csrf"]');if(!input){input=document.createElement('input');input.type='hidden';input.name='_csrf';form.append(input);}input.value=token()||'';
 }
 document.addEventListener('submit',e=>{if(e.target instanceof HTMLFormElement)proteger(e.target);},true);
 const submit=HTMLFormElement.prototype.submit;
 HTMLFormElement.prototype.submit=function(){proteger(this);return submit.call(this);};
 window.enviarOperacion=url=>{const destino=new URL(url,location.href);if(destino.origin!==location.origin)throw Error('Destino invalido');const f=document.createElement('form');f.method='POST';f.action=destino.href;document.body.append(f);f.submit();};
 document.addEventListener('click',e=>{const a=e.target.closest('a[href]');if(!a)return;const url=new URL(a.href,location.href);
  if(url.origin===location.origin && (/\/(eliminar|cambiar-estado)\//.test(url.pathname) || url.pathname==='/logout' || url.pathname.endsWith('/notificar-whatsapp'))) {
   e.preventDefault(); e.stopImmediatePropagation(); if(a.dataset.confirm && !confirm(a.dataset.confirm))return;window.enviarOperacion(url.href);
  }
 });
 document.addEventListener('DOMContentLoaded',()=>document.querySelectorAll('form').forEach(proteger));
})();
