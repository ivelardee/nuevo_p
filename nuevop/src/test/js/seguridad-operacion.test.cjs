const assert = require('node:assert/strict');
const test = require('node:test');
const fs = require('node:fs');
const vm = require('node:vm');
test('CSRF solo se adjunta a operaciones del mismo origen', async () => {
  const requests = [];
  class Form { submit() {} }
  const window = {fetch: async (input, init) => { requests.push({input, init}); }};
  vm.runInNewContext(fs.readFileSync('src/main/resources/static/js/seguridad-operacion.js', 'utf8'), {
    window, URL, Request, Headers, HTMLFormElement: Form,
    location: {href: 'https://tienda.example.com/ventas', origin: 'https://tienda.example.com'},
    document: {querySelector: () => ({content: 'token-seguro'}), addEventListener() {}}
  });
  await window.fetch('/ventas/guardar', {method: 'POST'});
  assert.equal(requests[0].init.headers.get('X-CSRF-TOKEN'), 'token-seguro');
  await window.fetch(new URL('https://otro.example.com/pago'), {method: 'POST'});
  assert.equal(requests[1].init.headers, undefined);
  await window.fetch('/ventas/listar'); assert.equal(requests[2].init.headers, undefined);
  await window.fetch(new Request('https://tienda.example.com/ventas/guardar', {method: 'POST'}));
  assert.equal(requests[3].init.headers.get('X-CSRF-TOKEN'), 'token-seguro');
});
