const {test} = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const vm = require('node:vm');
const path = require('node:path');
const source = fs.readFileSync(path.resolve(__dirname, '../../main/resources/static/js/pago-mercadopago.js'), 'utf8');
const settle = async () => { for (let i=0;i<20;i++) await new Promise(resolve=>setImmediate(resolve)); };

function page(responses, pedidoId = '10') {
    const elements = {};
    const calls = [], timers = [];
    let settings;
    const element = id => elements[id] ||= {hidden:false,value:'',dataset:{},events:{},
        addEventListener(event,fn){this.events[event]=fn;}, setAttribute(){}, reportValidity(){return true;}};
    function MercadoPago() {
        this.bricks = () => ({create:async (type,id,options) => {settings=options; return {unmount:async()=>{}};}});
        this.yape = () => ({create:async()=>({id:'yape-token'})});
    }
    const document = {body:{dataset:{pedidoId,csrf:'csrf-token'}}, getElementById:element};
    vm.runInNewContext(source, {document, window:{MercadoPago,addEventListener(){},history:{replaceState(){}}}, MercadoPago, Intl,
        FormData: class { constructor(form) {this.form=form;} },
        setTimeout(fn){timers.push(fn);return timers.length;}, clearTimeout(){},
        async fetch(url,request) {
            calls.push({url,request});
            const value=responses.shift();
            if(value instanceof Error) throw value;
            if(!value) throw new Error('sin conexión');
            return {ok:true,headers:{get:()=> 'application/json'},json:async()=>value};
        }
    });
    return {element,calls,timers,get settings(){return settings;}};
}
const state = estado => ({estado,importe:35.5,publicKey:'public-key',cancelado:false});

test('Finalizar compra abre la pasarela y prepara el pedido antes de iniciar el pago',async()=>{
    const p=page([{pedidoId:10,pagoUrl:'/mis-pedidos/10/mercadopago'},state('CREADO')],'');
    await settle(); assert.equal(p.calls.length,0);
    p.element('deliveryType').value='RECOJO'; p.element('deliveryType').events.change();
    assert.equal(p.element('deliveryAddress').disabled,true);
    assert.equal(p.element('summaryDelivery').textContent,'Recojo en tienda');
    await p.element('deliveryForm').events.submit({preventDefault(){}});
    assert.equal(p.calls[0].url,'/catalogo/pedido');
    assert.equal(p.calls[1].url,'/mis-pedidos/10/mercadopago/iniciar');
    assert.equal(p.element('deliveryForm').hidden,true);
    assert.equal(p.element('paymentControls').hidden,false);
    assert.ok(p.settings);
});

test('la dirección del resumen se actualiza mientras se completa la entrega',async()=>{
    const p=page([],'');await settle();
    p.element('deliveryType').value='DELIVERY';p.element('deliveryType').events.change();
    p.element('deliveryAddress').value='Av. Primavera 123, Lima';p.element('deliveryAddress').events.input();
    assert.equal(p.element('summaryAddress').textContent,'Av. Primavera 123, Lima');
});

test('recupera el inicio tras perder conexión sin bloquear Consultar estado',async()=>{
    const p=page([new Error('offline'),new Error('offline'),state('CREADO')]);
    await settle();
    assert.equal(p.element('refresh').disabled,false);
    await p.element('refresh').events.click();
    assert.ok(p.calls.every(c=>c.url.endsWith('/iniciar')));
    assert.equal(p.element('paymentControls').hidden,false);
});

test('envía el token de tarjeta y los datos del comprador con CSRF',async()=>{
    const p=page([state('CREADO'),state('APROBADO')]); await settle();
    await p.settings.callbacks.onSubmit({token:'card-token',payment_method_id:'visa',
        payer:{email:'buyer@example.com',identification:{type:'DNI',number:'12345678'}}},{paymentTypeId:'credit_card'});
    const request=p.calls[1];
    assert.ok(request.url.endsWith('/tarjeta'));
    const body=JSON.parse(request.request.body);
    assert.equal(body.token,'card-token'); assert.equal(body.tipo,'credit_card');
    assert.equal(request.request.headers['X-MP-CSRF'],'csrf-token');
    assert.equal(p.element('paymentControls').hidden,true);
});

test('respuesta incierta consulta el mismo intento y programa recuperación automática',async()=>{
    const p=page([state('CREADO'),new Error('timeout'),new Error('offline'),state('EN_PROCESO')]);
    await settle();
    await p.settings.callbacks.onSubmit({token:'card-token',payer:{}},{paymentTypeId:'debit_card'});
    assert.ok(p.calls[2].url.endsWith('/actualizar'));
    assert.equal(p.element('paymentControls').hidden,true);
    await p.timers.at(-1)();
    assert.ok(p.calls[3].url.endsWith('/actualizar'));
    assert.equal(p.calls.filter(c=>c.url.endsWith('/tarjeta')).length,1);
});

test('Yape borra OTP y envía únicamente el token, celular y correo',async()=>{
    const p=page([state('CREADO'),state('APROBADO')]); await settle();
    p.element('phone').value='111111111'; p.element('otp').value='123456';
    p.element('email').value='buyer@example.com';
    await p.element('yapeForm').events.submit({preventDefault(){}});
    const body=JSON.parse(p.calls[1].request.body);
    assert.ok(p.calls[1].url.endsWith('/yape'));
    assert.deepEqual(body,{token:'yape-token',celular:'111111111',email:'buyer@example.com'});
    assert.equal(p.element('otp').value,'');
});
