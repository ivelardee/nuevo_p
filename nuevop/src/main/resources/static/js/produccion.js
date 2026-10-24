document.addEventListener('DOMContentLoaded',()=>{
 const form=document.getElementById('formProduccion');if(!form)return;
 const ubicacion=document.getElementById('ubicacionProduccion'),responsable=document.getElementById('responsableProduccion');
 function filtrar(){responsable.value='';for(const option of responsable.options){if(!option.value)continue;option.hidden=option.dataset.ubicacion!==ubicacion.value;option.disabled=option.hidden;}}
 ubicacion.addEventListener('change',filtrar);filtrar();
 form.addEventListener('submit',e=>{if(!form.checkValidity())return; e.submitter.disabled=true;});
});
