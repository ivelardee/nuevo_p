const assert = require('node:assert/strict');
const test = require('node:test');
const fs = require('node:fs');
const vm = require('node:vm');
function preparar() {
  const elementos = new Map();
  const el = id => {
    if (!elementos.has(id)) elementos.set(id, {value: '', hidden: false, textContent: ''});
    return elementos.get(id);
  };
  const window = {};
  vm.runInNewContext(fs.readFileSync('src/main/resources/static/js/pago-mixto.js', 'utf8'), {
    window, document: {getElementById: el, addEventListener() {}}
  });
  return {window, el};
}
test('mixto conserva aportes y calcula vuelto sobre el efectivo', () => {
  const {window, el} = preparar();
  el('metodoPagoVenta').value = 'MIXTO';
  el('mixtoEFECTIVO').value = '40'; el('mixtoYAPE').value = '60'; el('mixtoRecibido').value = '50';
  const pagos = window.pagoMixtoLeer(100);
  assert.equal(pagos.length, 2); assert.equal(pagos[0].recibido, '50');
  window.pagoMixtoActualizar(100);
  assert.match(el('mixtoResumen').textContent, /Vuelto: S\/ 10.00/);
  assert.equal(el('pagoMixtoBox').hidden, false);
});
test('rechaza suma diferente y decimales invalidos', () => {
  const {window, el} = preparar(); el('mixtoEFECTIVO').value = '40'; el('mixtoYAPE').value = '59.99';
  assert.throws(() => window.pagoMixtoLeer(100), /exactamente/);
  el('mixtoYAPE').value = '60.001'; assert.throws(() => window.pagoMixtoLeer(100), /decimales/);
});
test('dos medios digitales no requieren efectivo', () => {
  const {window, el} = preparar(); el('mixtoYAPE').value = '60'; el('mixtoTARJETA').value = '40';
  assert.equal(window.pagoMixtoLeer(100).length, 2);
  el('mixtoYAPE').value = ''; assert.throws(() => window.pagoMixtoLeer(40), /dos medios/);
});
