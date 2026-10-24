const assert = require('node:assert/strict');
const fs = require('node:fs');
const vm = require('node:vm');
const path = require('node:path');
const root = path.resolve(__dirname, '../../main/resources');
const source = fs.readFileSync(path.join(root, 'static/js/configuracion.js'), 'utf8');
const template = fs.readFileSync(path.join(root, 'templates/configuracion.html'), 'utf8');
const targets = [...template.matchAll(/data-config-target="([^"]+)"/g)].map(match => match[1]);
assert.deepEqual(targets, ['#marca', '#contacto', '#slides', '#pagina-publica']);
assert.equal(template.includes('data-bs-toggle="tab"'), false);
function element() {
 const classes = new Set();
 return { hidden: false, style: {}, attrs: {}, handlers: {}, classList: {
  toggle(name, enabled) { enabled ? classes.add(name) : classes.delete(name); },
  contains(name) { return classes.has(name); }
 }, setAttribute(name, value) { this.attrs[name] = value; },
 addEventListener(name, fn) { this.handlers[name] = fn; }, focus() { this.focused = true; } };
}
function load(hash) {
 const tabs = targets.map(target => Object.assign(element(), {dataset: {configTarget: target}}));
 const panels = new Map(targets.map(target => [target, element()]));
 const savebar = element();
 const window = {location: {hash}, addEventListener(name, fn) { this[name] = fn; }};
 const document = {
  addEventListener(name, fn) { this[name] = fn; },
  querySelectorAll(selector) { return selector.includes('.config-tabs') ? tabs : []; },
  querySelector(selector) { return selector === '.brand-savebar' ? savebar : panels.get(selector); },
  getElementById() { return null; }
 };
 // Bootstrap deliberately absent: navigation must work using local JavaScript alone.
 vm.runInNewContext(source, {document, window, history: {replaceState(a, b, value) { window.location.hash = value; }}});

 return {tabs, panels, savebar, window};
}
function check(state, target) {
 for (const tab of state.tabs) {
  const active = tab.dataset.configTarget === target;
  assert.equal(tab.classList.contains('active'), active);
  assert.equal(tab.attrs['aria-selected'], String(active));
  assert.equal(state.panels.get(tab.dataset.configTarget).hidden, !active);
  assert.equal(state.panels.get(tab.dataset.configTarget).style.display, active ? 'block' : 'none');
  assert.equal(state.panels.get(tab.dataset.configTarget).classList.contains('show'), active);
 }
 assert.equal(state.savebar.hidden, !['#marca', '#contacto'].includes(target));
}
assert.match(template, /<script async src="https:\/\/cdn\.jsdelivr\.net\/npm\/sweetalert2@11">/);
assert.ok(template.indexOf('/js/configuracion.js') < template.indexOf('/js/bootstrap.bundle.min.js'));
const state = load('');
check(state, '#marca');
for (const index of [1, 2, 3, 0, 3, 2, 1, 0]) {
 state.tabs[index].handlers.click();
 check(state, targets[index]);
 assert.equal(state.window.location.hash, targets[index]);
}
for (const target of targets) check(load(target), target);
state.window.location.hash = '#pagina-publica';
state.window.hashchange();
check(state, '#pagina-publica');
state.tabs[3].handlers.keydown({key: 'ArrowRight', preventDefault() {}});
check(state, '#marca');
assert.equal(state.tabs[0].focused, true);
console.log('OK: all four tabs, repeated clicks, direct links, hash changes and keyboard navigation work without Bootstrap.');
