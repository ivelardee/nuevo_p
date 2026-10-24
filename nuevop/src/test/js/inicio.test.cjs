const assert=require('node:assert/strict');
const fs=require('node:fs');
const path=require('node:path');
const vm=require('node:vm');
const source=fs.readFileSync(path.resolve(__dirname,'../../main/resources/static/js/inicio.js'),'utf8');
function link(id){
 const classes=new Set();return {dataset:{publicSection:id},attrs:{},events:{},classList:{toggle(c,on){on?classes.add(c):classes.delete(c)}},setAttribute(k,v){this.attrs[k]=v},removeAttribute(k){delete this.attrs[k]},addEventListener(k,fn){this.events[k]=fn}};
}
const links=['inicio','catalogo','nosotros','bienestar','videos'].map(link);
const positions={nosotros:800,bienestar:1400,videos:2200};let scroll=0;
const sections=Object.fromEntries(Object.keys(positions).map(id=>[id,{id,getBoundingClientRect(){return {top:positions[id]-scroll}}}]));
const events={};let ready;let timer;
const window={location:{hash:''},addEventListener(k,fn){events[k]=fn}};
const document={body:{dataset:{}},documentElement:{style:{setProperty(){}}},addEventListener(k,fn){if(k==='DOMContentLoaded')ready=fn},getElementById(id){return sections[id]},querySelectorAll(s){return s.includes('[data-public-section]')?links:[]},querySelector(){return {getBoundingClientRect(){return {height:80}}}}};
vm.runInNewContext(source,{document,window,setTimeout(fn){timer=fn;return 1},clearTimeout(){timer=null},requestAnimationFrame(fn){fn()}});
ready();
function active(id){assert.deepEqual(links.filter(l=>l.attrs['aria-current']).map(l=>l.dataset.publicSection),[id]);}
active('inicio');
for(const id of ['nosotros','bienestar','videos']){
 links.find(l=>l.dataset.publicSection===id).events.click();active(id);
 window.location.hash='#'+id;events.hashchange();active(id);
 scroll=positions[id]-110;timer();active(id);
}
// Manual scroll tracks the visible section even if the URL retains a different hash.
events.wheel();scroll=900;events.scroll();active('nosotros');
scroll=1550;events.scroll();active('bienestar');
scroll=2300;events.scroll();active('videos');
scroll=0;events.scroll();active('inicio');
assert.equal(links.find(l=>l.dataset.publicSection==='catalogo').attrs['aria-current'],undefined);
console.log('OK: menú marca Nosotros, Bienestar y Videos al hacer clic, navegar con hash y desplazar la página.');
