const {test,expect}=require('@playwright/test');
async function login(page,usuario='operador.e2e'){
 await page.route('https://cdn.jsdelivr.net/**',route=>route.abort());
 await page.goto('/login',{waitUntil:'domcontentloaded'});
 await page.locator('[name="usuario"]').fill(usuario);await page.locator('[name="clave"]').fill(process.env.E2E_PASSWORD);
 await page.locator('button[type="submit"]').click();await expect(page).not.toHaveURL(/\/login/);
}
test('modulos administrativos e historial responden con sesion autorizada',async({page})=>{
 test.setTimeout(90000);await login(page);
 const rutas=['/','/clientes/listar','/productos/listar','/categorias/listar','/usuarios/listar','/perfiles/listar','/trabajadores','/proveedores','/pedidos','/promociones','/ubicaciones','/produccion','/reportes-spring','/ventas/listar','/ventas/nueva','/configuracion/gestion','/verificacion-pagos','/operacion','/usuarios/actividades'];
 for(const ruta of rutas){const response=await page.request.get(ruta);expect(response.status(),ruta).toBe(200);expect(await response.text(),ruta).toContain('admin-design.css');}
 await page.goto('/usuarios/actividades',{waitUntil:'domcontentloaded'});
 await expect(page.locator('table thead')).toContainText('Resultado');await expect(page.locator('table thead')).toContainText('IP');
 await expect(page.locator('tbody')).not.toContainText('Solicitud HTTP: POST');
 expect(await page.evaluate(()=>document.documentElement.scrollWidth<=innerWidth+2)).toBeTruthy();
});
test('ventas devuelve cliente local y rechaza documentos invalidos',async({page})=>{
 await login(page);const response=await page.request.get('/ventas/buscar-cliente/12345678');expect(response.status()).toBe(200);
 const cliente=await response.json();expect(cliente.origen).toBe('BD');expect(cliente.nombre_completo).toBe('Cliente de prueba E2E');
 const invalido=await page.request.get('/ventas/buscar-cliente/123');expect((await invalido.json()).error).toBe(true);
});
test('historial deniega el acceso a usuarios sin permiso',async({page})=>{
 await login(page,'limitado.e2e');const response=await page.request.get('/usuarios/actividades');expect(response.status()).toBe(403);
});

test('editar contacto no consulta API y registro publico no sobrescribe clientes',async({page})=>{
 await login(page);await page.goto('/clientes/listar',{waitUntil:'domcontentloaded'});
 const fila=page.locator('tr').filter({hasText:'12345678'}).first();
 await fila.locator('[data-click-action="editarCliente"]').click();
 await expect(page.locator('#editCelular')).toBeVisible();await expect(page.locator('#modalClienteBoton')).toBeEnabled();
 await page.locator('#editCelular').fill('949285522');await page.locator('#modalClienteBoton').click();await page.waitForURL(/\/clientes\/listar/);
 const consulta=await page.request.get('/ventas/buscar-cliente/12345678');expect((await consulta.json()).nombre_completo).toBe('Cliente de prueba E2E');
 await page.goto('/usuarios/actividades',{waitUntil:'domcontentloaded'});
 const evento=page.locator('tbody tr').filter({hasText:'Editó un cliente'}).first();await expect(evento).toContainText('949285522');await expect(page.locator('tbody')).not.toContainText('Solicitud HTTP: POST');
 const anonimo=await page.context().browser().newContext();const publico=await anonimo.newPage();await publico.route('https://cdn.jsdelivr.net/**',route=>route.abort());await publico.goto('http://127.0.0.1:18080/registro-cliente',{waitUntil:'domcontentloaded'});
 await publico.locator('[name="nombre"]').fill('Nombre intruso');await publico.locator('[name="documento"]').fill('12345678');await publico.locator('[name="correo"]').fill('intruso@example.invalid');await publico.locator('[name="clave"]').fill('prueba123');await publico.getByRole('button',{name:'Crear cuenta'}).click();await expect(publico).toHaveURL(/registro-cliente/);await expect(publico.locator('body')).toHaveAttribute('data-flash-error',/documento ya esta registrado/);
 const intacto=await page.request.get('/ventas/buscar-cliente/12345678');expect((await intacto.json()).nombre_completo).toBe('Cliente de prueba E2E');await anonimo.close();
});

test('cuenta de sucursal completa el paso de pago y registra su venta',async({page},info)=>{
 test.setTimeout(90000);await login(page,'sucursal.'+info.project.name+'.e2e');
 await page.goto('/ventas/nueva',{waitUntil:'domcontentloaded'});await expect(page.locator('#cajaTienda')).toBeVisible();
 await page.locator('#cajaTienda').selectOption({label:'Tienda E2E '+info.project.name});const responsables=page.locator('#cajaResponsable option[value]:not([value=""])');await expect(responsables.first()).toBeAttached();await page.locator('#cajaResponsable').selectOption(await responsables.first().getAttribute('value'));await page.locator('#cajaTurno').selectOption('PM');await page.locator('#cajaMonto').fill('0');
 const apertura=page.waitForResponse(r=>r.url().endsWith('/ventas/caja')&&r.request().method()==='POST');await page.locator('#formCaja button[type="submit"]').click();const caja=await(await apertura).json();await page.locator('#cajaActiva').selectOption(String(caja.id));await expect(page.locator('[data-producto-pos]').first()).toBeEnabled();await page.locator('[data-producto-pos]').first().click();
 await page.locator('#continuarVentaPagina').click();await expect(page).toHaveURL(/\/ventas\/pago/);
 const vendedores=page.locator('#ventaVendedor option[value]:not([value=""])');await expect(vendedores.first()).toBeAttached();await page.locator('#ventaVendedor').selectOption(await vendedores.first().getAttribute('value'));await page.locator('[data-click-action="usarSinCliente"]').click();const series=page.locator('#serieComprobante option[value]:not([value=""])');await page.locator('#serieComprobante').selectOption(await series.first().getAttribute('value'));await page.locator('#metodoPagoVenta').selectOption('EFECTIVO');await page.locator('#montoRecibido').fill('10');
 const venta=page.waitForResponse(r=>r.url().endsWith('/ventas/guardar')&&r.request().method()==='POST');await page.locator('#btnGuardarVenta').click();expect((await(await venta).json()).status).toBe('success');
});
