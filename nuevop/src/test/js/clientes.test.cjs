const test=require('node:test'),assert=require('node:assert/strict'),fs=require('node:fs'),vm=require('node:vm');
function entorno(fetch){
 const e={};for(const id of ['editClienteId','editDocumento','editClienteNombre','consultaDocumentoEstado','consultarDocumentoCliente','modalClienteBoton','modalCliente'])e[id]={value:'',eventos:{},addEventListener(n,f){this.eventos[n]=f},setCustomValidity(v){this.validacion=v}};
 e.editDocumento.form={addEventListener(){}};let timer;
 vm.runInNewContext(fs.readFileSync('src/main/resources/static/js/clientes.js','utf8'),{document:{getElementById(id){return e[id]},addEventListener(){},body:{focus(){}}},fetch,AbortController,setTimeout(f){timer=f;return 1},clearTimeout(){timer=null}});
 return {e,async input(d){e.editDocumento.value=d;e.editDocumento.eventos.input();if(timer)await timer()}};
}
test('consulta automatica completa el nombre',async()=>{
 const urls=[];const {e,input}=entorno(async url=>{urls.push(url);return {ok:true,json:async()=>({nombre_completo:'MARIA PEREZ'})}});
 await input('12345678');assert.equal(urls[0],'/clientes/buscar-documento/12345678');assert.equal(e.editClienteNombre.value,'MARIA PEREZ');assert.equal(e.modalClienteBoton.disabled,false);
});
test('formato invalido no consulta y fallo API bloquea guardar',async()=>{
 let n=0;const {e,input}=entorno(async()=>{n++;return {ok:false,json:async()=>({error:true,mensaje:'No disponible'})}});
 await input('123');assert.equal(n,0);await input('12345678');assert.equal(e.modalClienteBoton.disabled,true);assert.equal(e.editClienteNombre.value,'');assert.equal(e.consultaDocumentoEstado.textContent,'No disponible');
});
test('respuesta atrasada no rellena documento cambiado',async()=>{
 let resolver;const {e,input}=entorno(()=>new Promise(r=>resolver=r));const pendiente=input('12345678');await input('123');resolver({ok:true,json:async()=>({nombre_completo:'NOMBRE ANTIGUO'})});await pendiente;
 assert.equal(e.editClienteNombre.value,'');assert.equal(e.modalClienteBoton.disabled,true);
});

test('editar contacto reutiliza nombre local sin consultar API',()=>{
 const {e}=entorno(()=>{throw Error('No debe consultar API')});e.editClienteId.value='8';e.editDocumento.value='12345678';e.editClienteNombre.value='MARIA';e.modalCliente.eventos['shown.bs.modal']();assert.equal(e.modalClienteBoton.disabled,false);assert.equal(e.editClienteNombre.value,'MARIA');assert.equal(e.editDocumento.validacion,'');
});
