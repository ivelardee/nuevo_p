const test=require('node:test'),assert=require('node:assert/strict'),fs=require('node:fs'),vm=require('node:vm');
const archivo=fs.readFileSync('src/main/resources/static/js/venta-listar.js','utf8');
const codigo=archivo.slice(archivo.indexOf('async function buscarCliente() {'),archivo.indexOf('function toggleFormasPago()'));
for(const origen of ['BD','API'])test('ventas usa una sola busqueda y muestra origen '+origen,async()=>{
 const e={clienteDocumento:{value:'12345678'},sinCliente:{},clienteHelp:{},nombreCliente:{}};const urls=[];
 const contexto={document:{getElementById(id){return e[id]}},Swal:{fire(){throw Error('Alerta inesperada')}},fetch:async url=>{urls.push(url);return {ok:true,json:async()=>({nombre_completo:'MARIA PEREZ',origen})}}};
 vm.createContext(contexto);vm.runInContext(codigo,contexto);await contexto.buscarCliente();
 assert.equal(urls.length,1);assert.equal(urls[0],'/ventas/buscar-cliente/12345678');assert.equal(e.nombreCliente.value,'MARIA PEREZ');assert.match(e.clienteHelp.textContent,origen==='BD'?/sistema/:/API/);
});
test('un documento incompleto no dispara busquedas',async()=>{
 const e={clienteDocumento:{value:'123'},sinCliente:{}};let alertas=0;
 const contexto={document:{getElementById(id){return e[id]}},Swal:{fire(){alertas++}},fetch(){throw Error('No debe consultar')}};
 vm.createContext(contexto);vm.runInContext(codigo,contexto);await contexto.buscarCliente();assert.equal(alertas,1);
});
