const { test, expect } = require('@playwright/test');
const password = process.env.E2E_PASSWORD;
async function login(page, usuario='operador.e2e') {
  await page.goto('/login', {waitUntil: 'domcontentloaded'});
  await page.locator('[name="usuario"]').fill(usuario);
  await page.locator('[name="clave"]').fill(password);
  await page.locator('button[type="submit"]').click();
  await expect(page).not.toHaveURL(/\/login/);
}
async function noOverflow(page) {
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth + 2)).toBeTruthy();
}
test('portada, catálogo y login se adaptan a la pantalla', async ({page}) => {
  for (const path of ['/inicio','/catalogo','/login','/registro-cliente']) {
    const response=await page.goto(path, {waitUntil: 'domcontentloaded'});
    expect(response.status()).toBe(200);
    await noOverflow(page);
  }
});
test('un usuario sin permisos no puede consultar APIs administrativas', async ({page}) => {
  await login(page,'limitado.e2e');
  for (const path of ['/productos/api/listar','/ventas/detalle/1','/cotizaciones/api/activas','/usuarios/listar']) {
    const response=await page.request.get(path);
    expect(response.status(),path).toBe(403);
  }
});
test('jornada: abrir caja, registrar venta y cerrar con arqueo', async ({page}, testInfo) => {
  test.setTimeout(90000);
  // La venta y el cierre deben funcionar aunque el CDN externo no responda.
  await page.route('https://cdn.jsdelivr.net/**',route=>route.abort());
  await login(page);
  await page.goto('/ventas/nueva', {waitUntil: 'domcontentloaded'});
  if (!(await page.locator('#configurarCaja').evaluate(el => el.open))) await page.locator('#configurarCaja summary').click();
  const tiendas=page.locator('#cajaTienda option[value]:not([value=""])');
  await expect(tiendas.first()).toBeAttached();
  await page.locator('#cajaTienda').selectOption({label:'Tienda E2E '+testInfo.project.name});
  const responsables=page.locator('#cajaResponsable option[value]:not([value=""])');
  await expect(responsables.first()).toBeAttached();
  await page.locator('#cajaResponsable').selectOption(await responsables.first().getAttribute('value'));
  await page.locator('#cajaTurno').selectOption('AM');
  await page.locator('#cajaMonto').fill('50');
  const apertura=page.waitForResponse(r=>r.url().endsWith('/ventas/caja')&&r.request().method()==='POST');
  await page.locator('#formCaja button[type="submit"]').click();
  const cajaAbierta=await (await apertura).json();
  await expect(page.locator('#cajaMensaje')).toContainText('Caja abierta');
  await page.locator('#cajaActiva').selectOption(String(cajaAbierta.id));
  await expect(page.locator('[data-producto-pos]').first()).toBeEnabled();
  await page.locator('[data-producto-pos]').first().click();
  await page.locator('#continuarVentaPagina').click();
  await expect(page).toHaveURL(/\/ventas\/pago/);
  const vendedores=page.locator('#ventaVendedor option[value]:not([value=""])');
  await expect(vendedores.first()).toBeAttached();
  await page.locator('#ventaVendedor').selectOption(await vendedores.first().getAttribute('value'));
  await expect(page.locator('#ventaVendedor')).not.toHaveValue('');
  await page.locator('[data-click-action="usarSinCliente"]').click();
  const series=page.locator('#serieComprobante option[value]:not([value=""])');
  await page.locator('#serieComprobante').selectOption(await series.first().getAttribute('value'));
  await page.locator('#metodoPagoVenta').selectOption('EFECTIVO');
  await page.locator('#montoRecibido').fill('10');
  // Retener la carga al volver a ventas para reproducir una conexión lenta.
  let liberarCaja;
  const cargaCaja=new Promise(resolve=>{liberarCaja=resolve;});
  await page.route('**/ventas/caja',async route=>{
    if(route.request().method()==='GET') await cargaCaja;
    await route.continue();
  });
  const saved=page.waitForResponse(r=>r.url().endsWith('/ventas/guardar')&&r.request().method()==='POST');
  await page.locator('#btnGuardarVenta').click();
  expect((await (await saved).json()).status).toBe('success');
  await page.waitForURL(/\/ventas\/nueva/);
  await noOverflow(page);
  await expect(page.locator('#cerrarCaja')).toBeDisabled();
  liberarCaja();
  await page.locator('#cajaActiva').selectOption(String(cajaAbierta.id));
  await expect(page.locator('#cajaActiva')).not.toHaveValue('');
  await expect(page.locator('#cerrarCaja')).toBeEnabled();
  const arqueo=page.waitForResponse(r=>/\/ventas\/caja\/\d+\/arqueo$/.test(r.url()));
  await page.locator('#cerrarCaja').click();
  expect((await arqueo).status()).toBe(200);
  await expect(page.locator('.swal2-input')).toBeVisible();
  await page.locator('.swal2-input').fill('60');
  await page.locator('.swal2-confirm').click();
  await expect(page.locator('#cajaMensaje')).toContainText('Caja cerrada');
  const history=await page.goto('/ventas/caja/historial', {waitUntil: 'domcontentloaded'});
  expect(history.status()).toBe(200);
  await expect(page.locator('body')).toContainText('vendedor.e2e');
  await expect(page.locator('body')).toHaveClass(/module-page/);
  await expect(page.locator('.module-page-header')).toContainText('Historial de cajas');
  await noOverflow(page);
  await page.screenshot({path: `target/cajas-${testInfo.project.name}.png`, fullPage:true});
  await page.getByRole('link',{name:'Ver ventas',exact:true}).first().click();
  await expect(page.locator('.module-page-header')).toContainText('Caja #');
  await expect(page.locator('main')).toContainText('Arqueo y cobros');
  await noOverflow(page);
  const excel = await page.request.get(await page.getByRole('link',{name:'Descargar Excel'}).getAttribute('href'));
  expect(excel.status()).toBe(200);
  expect(excel.headers()['content-type']).toContain('spreadsheetml');
  expect((await excel.body()).length).toBeGreaterThan(100);
  const pdf = await page.request.get(await page.getByRole('link',{name:'Descargar PDF'}).getAttribute('href'));
  expect(pdf.status()).toBe(200);
  expect(pdf.headers()['content-type']).toContain('application/pdf');
  expect(pdf.headers()['content-disposition']).toContain('attachment;');
  expect((await pdf.body()).subarray(0,5).toString()).toBe('%PDF-');
  const ticketCaja = await page.request.get(await page.getByRole('link',{name:'Ver ticket (80 mm)'}).getAttribute('href'));
  expect(ticketCaja.status()).toBe(200);
  expect(ticketCaja.headers()['content-disposition']).toContain('inline;');
  expect((await ticketCaja.body()).subarray(0,5).toString()).toBe('%PDF-');
  const comprobanteURL = await page.locator('main a[href^="/ventas/ticket/"]').first().getAttribute('href');
  const ticketVenta = await page.request.get(comprobanteURL + '?ticket=true');
  expect(ticketVenta.status()).toBe(200);
  expect(ticketVenta.headers()['content-disposition']).toContain('inline;');
  expect((await ticketVenta.body()).subarray(0,5).toString()).toBe('%PDF-');
  await page.screenshot({path: `target/caja-detalle-${testInfo.project.name}.png`, fullPage:true});
});
