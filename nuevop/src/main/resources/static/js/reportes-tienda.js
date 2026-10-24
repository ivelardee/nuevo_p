(() => {
    const search=document.getElementById('buscarMercaderia');
    const rows=[...document.querySelectorAll('[data-merchandise-row]')];
    const count=document.getElementById('merchandiseResultCount');
    const empty=document.getElementById('noMerchandiseMatches');
    const normalize=value=>String(value||'').normalize('NFD').replace(/[\u0300-\u036f]/g,'').toLocaleLowerCase('es').trim();
    search?.addEventListener('input',()=>{
        const query=normalize(search.value);let visible=0;
        rows.forEach(row=>{const product=row.querySelector('td');row.hidden=!normalize(product?.textContent).includes(query);if(!row.hidden)visible++;});
        if(count)count.textContent=`${visible} de ${rows.length} producto(s) en la consulta`;
        if(empty)empty.hidden=visible>0;
        const title=document.getElementById('merchandiseEmptyTitle'),message=document.getElementById('merchandiseEmptyMessage');
        if(title)title.textContent=query?'No hay coincidencias para esta búsqueda':'No hay productos para estos filtros';
        if(message)message.textContent=query?'Prueba otro nombre o limpia la búsqueda.':'Prueba otra marca, proveedor o ubicación.';
    });
})();
