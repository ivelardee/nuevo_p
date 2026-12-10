## Proyecto para compartir

El repositorio contiene el codigo fuente y las pruebas. Las compilaciones,
dependencias descargadas, configuraciones privadas, documentos academicos y
evidencias locales quedan fuera de Git. La carpeta `deploy/` se retiro de esta
version; las migraciones de `src/main/resources/db/` se conservan porque forman
parte del programa.

Si se necesita un paquete ejecutable, `./operacion/Build-Production.ps1` genera
`dist-production/natural-time-entrega.zip` junto a su `.sha256`. Incluye el JAR,
configuracion de ejemplo, iniciador y herramientas de respaldo. No incluye
las guias ni los servicios de instalacion de la antigua carpeta `deploy/`.

El SMS ahora falla explicitamente si falta configuracion o el proveedor rechaza
la solicitud. No registra codigos y descarta retos cuyo envio fallo. Configurar
`SMS_BASE_URL`, `SMS_API_KEY` y `SMS_SENDER` en el archivo privado si se usara SMS.

## Operacion, pagos mixtos y preparacion para internet

El proyecto incluye pagos mixtos, arqueo e historial de cajas. Los cobros reales y la publicacion requieren configurar y verificar los servicios del negocio.

# Natural Time

Aplicación web para catálogo, pedidos, ventas, caja, productos, inventario y reportes. Desarrollada con Java 21, Spring Boot 3.5.5, Maven, Thymeleaf y MySQL.

Este README reúne la documentación del proyecto. Todas las rutas y los comandos se refieren a la carpeta `nuevop`, donde se encuentra `pom.xml`.

## Índice

- [Inicio del proyecto](#inicio-del-proyecto)
- [Estructura de carpetas](#estructura-de-carpetas)
- [Base de datos](#base-de-datos-del-proyecto)
- [Página de inicio y videos](#página-de-inicio-y-videos)
- [Productos y ofertas](#productos-etiquetas-y-ofertas-por-cantidad)
- [Ventas e inventario](#ventas-reportes-e-ingresos)
- [Caja y reportes](#caja-por-tienda-y-reportes)
- [Mercado Pago de prueba](#mercado-pago-de-prueba-perú)
- [Diseño de módulos](#diseño-compartido-de-módulos)
- [Referencias técnicas](#referencias-técnicas)

## Inicio del proyecto

1. Instalar Java 21 y disponer de MySQL con la base `natural_time`. Para una instalación nueva, importar `natural_time_estructura.sql` siguiendo la sección de base de datos; los datos del negocio se registran después desde los módulos.
2. Revisar la conexión en `src/main/resources/application.properties`. Guardar las credenciales locales en `application-secrets.properties`, que está excluido de Git.
3. Abrir una terminal en `nuevop` y ejecutar:

```powershell
.\mvnw.cmd spring-boot:run
```

El proyecto incluye Maven Wrapper. La configuración usa `spring.jpa.hibernate.ddl-auto=update`: al iniciar, Hibernate puede actualizar el esquema. Los archivos SQL antiguos de `acceso_completo` no son un respaldo actual de `natural_time`.

Para comprobar los servicios de contenido y el controlador de inicio:

```powershell
.\mvnw.cmd '-Dtest=ContenidoInicioServiceTest,InicioControllerTest' test
```

Las notas de verificación dentro de las guías recogen comprobaciones de sus implementaciones originales; no representan una ejecución completa reciente. La reorganización de documentación no ejecuta operaciones sobre MySQL.

## Estructura de carpetas

Las cuentas del personal se crean y administran desde el módulo **Usuarios**, seleccionando el perfil y el campo **Almacén o sucursal asignada**. Los usuarios se guardan en MySQL; no se administran mediante archivos de texto con contraseñas. El inicializador de inventario registra ubicaciones, no cuentas de sucursales.

| Ruta | Contenido |
| --- | --- |
| `src/main/java` | Controladores, servicios, modelos y configuración Java. |
| `src/main/resources/templates` | Pantallas Thymeleaf. |
| `src/main/resources/static` | CSS, JavaScript y recursos públicos del programa. |
| `src/main/resources/static/pagos` | QR de Yape/Plin utilizado en ventas. |
| `src/main/resources/static/vendor` | Chart.js para los gráficos y su licencia. |
| `src/test` | Pruebas del proyecto. |
| `imagenes` | Imágenes administradas: productos, usuarios, logos, slides y comprobantes. Las dos ubicaciones anteriores se unificaron aquí. |
| `contenido-inicio` | Definición de campos, contenido editable de la portada y videos. |
| Respaldos externos | Copias locales de datos guardadas fuera del proyecto; consultar la sección de base de datos. |
| `target` | Resultado de compilación y pruebas; Maven lo regenera. |
| `pom.xml` | Dependencias y configuración de compilación. |
| `natural_time_estructura.sql` | Estructura de las 36 tablas de MySQL, sin registros ni credenciales. |
| `README.md` | Documentación central del proyecto. |

La aplicación busca las imágenes administradas en `imagenes/` desde su directorio de ejecución. Iniciarla desde `nuevop` permite usar la carpeta unificada. Las imágenes estáticas incluidas con el programa permanecen en `src/main/resources/static/imagenes`.

`Chart.js-LICENSE.md` se mantiene junto a la biblioteca porque contiene la licencia de terceros.

## Base de datos del proyecto

La aplicación está configurada para usar `natural_time` en MySQL local (`localhost:3306`), según `src/main/resources/application.properties`.

La base activa reside en MySQL; no es un archivo SQL de esta carpeta. No se ha modificado ni eliminado ninguna base de MySQL durante esta limpieza.

### SQL de instalación

`natural_time_estructura.sql` se exportó desde la base actual el 24 de octubre de 2026. Contiene las 36 tablas con sus columnas, claves primarias, índices y relaciones. No incluye usuarios registrados, clientes, ventas, contraseñas, claves de API ni otros registros. Puede versionarse en el repositorio y no sustituye a un respaldo de datos.

Para una instalación nueva, abrir el cliente MySQL desde `nuevop`, usando el usuario de MySQL correspondiente:

```powershell
mysql -u TU_USUARIO_MYSQL -p
```

Después, ejecutar en el cliente MySQL:

```sql
CREATE DATABASE natural_time CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE natural_time;
SOURCE natural_time_estructura.sql;
```

Si se usa MySQL Workbench, crear la base vacía, seleccionarla como esquema predeterminado y abrir y ejecutar el archivo SQL. Este archivo está destinado a una base vacía: no importarlo sobre la base en uso. No contiene instrucciones para borrar tablas existentes.

Al iniciar la aplicación se ejecutan sus inicializadores de perfiles, permisos, ubicaciones y series. Para crear el primer administrador cuando aún no existe, configurar `app.admin.initial-password` en `application-secrets.properties`. Las cuentas de sucursales se crean después desde el módulo Usuarios. El SQL no incorpora una contraseña de administrador.

### Respaldos históricos

Los tres SQL históricos de `acceso_completo` se retiraron del proyecto y se conservaron en:
`C:/Users/IRWIN/AppData/Local/CodexCleanup/sql-historicos-20261024-143039/historicos/`

Los respaldos locales se conservan fuera del proyecto en: `C:/Users/IRWIN/AppData/Local/CodexCleanup/respaldos-20261024-144653/respaldos-locales`.

## Página de inicio y videos

- Portada pública: `/inicio`. La raíz `/` redirige a esta página para visitantes y clientes; el personal mantiene su panel actual.
- Administración: Configuración → Editar página de inicio y videos (`/configuracion/inicio`). Requiere permiso de edición de «Gestión Slider y Logo».
- Se puede editar la presentación de la empresa, publicar videos con título y descripción y eliminarlos con confirmación.
- Archivos: MP4 o WebM, hasta 30 MB por video y 24 videos publicados. Se recomienda MP4 H.264/AAC. El navegador determina la compatibilidad del códec. No se realiza transcodificación.
- Los contactos se toman de la configuración de marca existente. Los consejos contienen enlaces a las fuentes consultadas.
- Los dos JSON están juntos en `contenido-inicio/`: `contenido.json` guarda los cambios del usuario y `contenido-inicio-campos.json` define los campos del editor. Maven incluye únicamente la definición de campos como recurso del programa; los datos del usuario y los videos permanecen fuera del JAR y de Git. La definición de campos sí se versiona.
- El contenido editable se guarda relativo al directorio de ejecución. Respaldar la carpeta completa. Puede configurarse una ruta absoluta persistente con `file.home-dir`; esto cambia la ubicación de los datos y videos, mientras la definición de campos se carga desde el programa.
- El almacenamiento local está diseñado para una sola instancia de la aplicación. En despliegues con varias instancias se necesita almacenamiento compartido con coordinación de escrituras.
- Reiniciar Spring Boot para aplicar los cambios.

### Verificación

`./mvnw.cmd "-Dtest=ContenidoInicioServiceTest,InicioControllerTest" test`

Se verifican persistencia entre instancias del servicio, borrado, rutas inválidas, rechazo de archivos disfrazados, permisos y token de formulario. Se comprobó además la carga de `/inicio` en el navegador con la base de datos local.

### Marca y campañas compartidas

La portada y el catálogo usan `LogoConfigService` y `SliderService.listarActivos()`. El logo público configurado para catálogo aparece también en el encabezado y pie de inicio; si está vacío, se usa el principal. Los slides activos respetan su orden y comparten imagen, título, descripción, texto del botón y destino. Sin enlace, el botón de inicio abre el catálogo. Sin slides, se presenta la ilustración de respaldo. El carrusel de inicio usa controles manuales accesibles, sin avance automático.

Administrar en Configuración → Marca, inicio y catálogo. Guardar y recargar las páginas para ver los cambios. El catálogo mantiene accesos a Inicio, Nosotros, Bienestar y Videos, además del carrito y favoritos.

## Productos, etiquetas y ofertas por cantidad

Al registrar un producto, deja **Código de barras** vacío para generar un código
interno único. También puedes escanear el código del fabricante. Al editar, un
campo vacío conserva el código ya asignado para no invalidar etiquetas impresas.

En la lista de productos, el botón de código de barras descarga la etiqueta PDF
y el botón de impresora abre el PDF para imprimirlo. La etiqueta mide aproximadamente
80 × 50 mm e incluye nombre, precio unitario, código y oferta, cuando corresponda.
Para productos anteriores sin código, el botón genera uno y descarga la etiqueta.

**Presentación / contenido** describe la unidad vendida (por ejemplo, bolsa de
500 g). **Unidades por caja** indica el contenido de una caja del proveedor.
**Costo unitario de referencia** es un dato de respaldo para reportes cuando no
existe un costo de compra. Ninguno de esos campos modifica el precio de venta.

Para configurar **3 por S/ 32**, registra precio unitario S/ 12, unidades del
paquete 3 y precio del paquete S/ 32. Deja ambos campos de oferta vacíos para
desactivarla. La oferta debe ofrecer ahorro respecto al precio unitario.

El carrito y las ventas aplican la oferta automáticamente: 3 unidades cuestan
S/ 32; 4, S/ 44; 6, S/ 64. Se descuentan las unidades físicas del inventario,
no una cantidad de paquetes. Las unidades sobrantes mantienen el precio unitario.
Si una promoción unitaria resulta más económica, se utiliza ese precio menor.
El servidor calcula el importe y no confía en el total enviado por el navegador.

Los pedidos guardan sus precios al crearse: cambiar una oferta no altera un pago
pendiente ni un pedido anterior. Los descuentos se reflejan en la nota de venta.
# Preparacion de operacion y publicacion

El codigo incorpora pagos mixtos presenciales, arqueo, auditoria, conteos fisicos, alertas, lotes opcionales, configuracion de produccion y herramientas de respaldo. No se ha publicado un servidor ni activado una cuenta de cobros reales.

## Pago presencial mixto

En Nueva venta, continuar al pago y elegir MIXTO. Indicar el aporte de cada medio: efectivo, Yape, Plin, tarjeta o transferencia. Se admite cualquier combinacion de dos a cinco medios. Cada medio aparece una sola vez; sumar sus operaciones si se uso mas de una vez. Las referencias son opcionales.

Ejemplo: total S/ 100, efectivo S/ 40 y Yape S/ 60. Si se reciben S/ 50 en efectivo, el vuelto es S/ 10. Se conservan S/ 40 como ingreso efectivo de la venta; Yape no incrementa el efectivo de caja. El servidor calcula la venta y exige que los aportes coincidan con ese total, sin confiar en el importe calculado por el navegador. No se acepta vuelto para medios digitales. Se muestra el desglose en el detalle y PDF.

El registro presencial de Yape, tarjeta o transferencia es una declaracion del operador: este debe verificar la operacion en el dispositivo o cuenta del negocio. No representa una aprobacion automatica del banco.

## Arqueo y movimientos

Abrir caja con el monto inicial real. El boton Ingreso / egreso registra movimientos de efectivo con motivo y usuario. El cierre requiere contar el efectivo. Si hay diferencia respecto de lo esperado, se exige una explicacion. El cierre guarda esperado, contado, diferencia, observacion y fecha; no puede cerrarse por el metodo antiguo que omitia arqueo.

Efectivo esperado = inicial + aportes efectivos de ventas + ingresos manuales - egresos manuales. El vuelto ya se descuenta mediante el aporte neto de la venta. Las devoluciones de dinero se registran como egresos cuando efectivamente se pagan; una nota de credito por si sola no confirma un reembolso de efectivo.

Las ventas antiguas sin desglose se contabilizan por su medio registrado. Una venta antigua marcada MIXTO sin detalle, o sin medio de pago, bloquea el arqueo hasta su regularizacion. El panel Operacion muestra los ultimos 50 cierres.

## Inventario y lotes

El administrador entra a Operacion y alertas desde el menu de inicio, o a `/operacion`. El conteo fisico guarda responsable, motivo, saldo anterior y posterior. Nunca se generan cantidades iniciales a partir de suposiciones.

Con `LOTES_ENABLED=false`, se mantiene el inventario por producto y ubicacion. Las alertas de vencimiento del historial de ingresos son orientativas: no representan unidades restantes de cada lote.

Para usar trazabilidad real:

1. Detener temporalmente ventas, transferencias e ingresos durante el inventario fisico.
2. Activar `LOTES_ENABLED=true` y reiniciar. Mientras no haya lotes conciliados, las salidas sin lotes suficientes se rechazan.
3. En Operacion registrar cada producto, ubicacion, codigo de lote, fecha de vencimiento y cantidad fisica. Completar todos los lotes de esa ubicacion antes de habilitarla para vender. El stock total pasa a ser la suma de los lotes contados. Para retirar un lote inexistente, registrar cantidad cero con motivo.
4. Los nuevos ingresos registran lote y vencimiento. Las ventas y produccion seleccionan primero el lote vigente que vence antes (FEFO). No usan vencidos. Los ajustes por dano o merma permiten retirarlos. Las transferencias conservan lote y fecha.
5. Las devoluciones con trazabilidad reponen los lotes originales. Una venta anterior a la activacion no tiene lotes identificados; su retorno requiere conteo fisico, sin inventar un lote.

La trazabilidad no se reconstruye a partir del historial viejo. La modificacion del stock desde la ficha del producto se bloquea cuando el modo por lotes esta activo. El registro de solicitudes y los movimientos documentan cambios; la auditoria no pretende impedir que un administrador de la base altere directamente los datos.

## Configuracion para internet

La guía para un servidor Linux está en [deploy/linux/README.md](deploy/linux/README.md); para un equipo Windows, en [deploy/windows/README.md](deploy/windows/README.md). El dominio y equipo se definirán con la empresa. Incluye configuración privada, respaldo programado y restauración en destinos vacíos. Construir el paquete aislado con `operacion/Build-Production.ps1` para no alterar una aplicación local que esté ejecutándose.

Copiar `prod.env.example` a un archivo privado fuera de Git y usar `operacion/start-production.py --env RUTA_PRIVADA --jar RUTA_JAR`, o configurar esas variables en el servicio del servidor. Los archivos de ejemplo no contienen credenciales reales. Configurar base, directorios persistentes y correo antes del arranque. Spring no carga el ejemplo automaticamente; el iniciador incluido lo lee explicitamente sin ejecutar comandos del archivo.

Compilar desde `nuevop`:

```powershell
.\mvnw.cmd -Pproduction -DskipTests clean package
```

El perfil Maven `production`, junto con `clean`, excluye la configuracion local de `application.properties` del JAR. Evita publicar un paquete construido con las propiedades privadas de desarrollo. Activar ademas el perfil de ejecucion `prod` con `SPRING_PROFILES_ACTIVE=prod`; son perfiles distintos y se requieren ambos.

```powershell
$env:SPRING_PROFILES_ACTIVE = 'prod'
java -jar target/acceso-0.0.1-SNAPSHOT.jar
```

Se exige esquema validado, HTTPS mediante proxy, cookies Secure/HttpOnly/SameSite, tiempo de sesion, tokens CSRF y autenticacion para rutas administrativas. Borrar, activar/desactivar, notificar por WhatsApp y cerrar sesion utilizan POST. El script compartido protege formularios y fetch del mismo origen; no envia tokens a dominios externos.

`nginx.conf.example` muestra el proxy HTTPS. Sustituir dominio y rutas de certificados. El programa escucha solo en loopback; no abrir el puerto 8080 a internet. Las cabeceras de proxy solo deben aceptarse desde el proxy local de confianza. La doble verificacion se activa por defecto en produccion y requiere correo funcional. Mantener una sola instancia mientras las sesiones, codigos y archivos residan localmente.

La comprobacion `/operacion/salud` requiere administrador y devuelve disponibilidad de base. Los registros rotan en `APP_LOG_DIR`; revisar errores y resultados de respaldos con regularidad.

## Migracion del esquema

Antes de iniciar esta version sobre datos reales:

1. Respaldar la base y archivos actuales y ensayar restauracion en una base vacia de prueba.
2. En una base vacía de ensayo, arrancar el JAR de producción con Flyway habilitado y `ddl-auto=validate`; las migraciones versionadas crean el esquema.
3. Para una base existente sin historial Flyway, ensayar primero su adopción con `app.schema.adoptar-base-existente=true`. El manifiesto debe coincidir antes de crear la línea base. Si falla, revisar el esquema; no desactivar las verificaciones ni aplicar `update` para saltarse el error.
4. Ejecutar las pruebas, verificar imágenes y comparar los registros existentes antes de repetir el procedimiento sobre la base respaldada durante una ventana de mantenimiento.

Crear un archivo de cliente MySQL privado, fuera del repositorio, con permisos de lectura restringidos:

```ini
[client]
host=127.0.0.1
user=usuario_migracion
password=CONFIGURAR_PRIVADAMENTE
```

El archivo privado de cliente se utiliza con las herramientas de respaldo y restauracion siguientes. Para arrancar contra una copia, establecer `SPRING_DATASOURCE_URL=jdbc:mysql://localhost:3306/NOMBRE_COPIA` y ejecutar `./mvnw.cmd spring-boot:run`. Revisar los errores de DDL: un mensaje de arranque exitoso por si solo no garantiza que todas las alteraciones se hayan aplicado. Hibernate no proporciona rollback automatico; MySQL puede confirmar DDL parcialmente.

El repositorio incluye Flyway, migraciones `V1` y `V2`, y el ejecutor `operacion/Migrate.ps1`. El perfil prod aplica migraciones y valida las entidades. No modificar migraciones ya aplicadas: agregar una nueva versión y ensayarla sobre una copia. La integración continua también comprueba el arranque del JAR prod contra una base MySQL 8.4 vacía.

El perfil `prod` utiliza `ddl-auto=validate`. Nunca cambiarlo a `update` para saltarse un fallo de migracion en produccion.

La tabla historica `lote_stock` se conserva sin modificar. El nuevo control opcional por sede utiliza `lote_stock_operacion`: los registros antiguos no incluyen ubicacion y no se copian automaticamente a una sede supuesta. Mantener `LOTES_ENABLED=false` hasta conciliar productos, ubicaciones y cantidades desde conteos fisicos. La actualizacion no altera el stock de productos ni el inventario por sede.

La autenticacion y CSRF estan activos por defecto tambien en desarrollo. Un primer acceso HTML a un modulo privado redirige al login; una solicitud API anonima recibe 401. Las sesiones usan cookies, sin incluir identificadores en las URL.

## Respaldos y recuperacion

El directorio `APP_DATA_DIR` contiene `imagenes/` y `contenido-inicio/`. Migrar alli los archivos que hoy estan en carpetas relativas antes de usar el perfil prod.

```powershell
.\operacion\Backup.ps1 -DefaultsFile C:\Privado\backup.cnf -Database natural_time -DataDirectory C:\NaturalTime\datos -Destination D:\Respaldos\NaturalTime
```

Estas herramientas requieren `mysql`/`mysqldump` compatibles con el servidor. El volcado usa una transaccion consistente para tablas InnoDB; no realizar cambios de estructura mientras se respalda. Programar el respaldo de archivos cuando no haya modificaciones de contenido o cargas en curso. Los respaldos contienen informacion del negocio: restringir el directorio, mantener una copia externa y definir retencion. No se borran automaticamente respaldos anteriores.

El comando genera un respaldo bajo demanda; no registra tareas programadas. Para automatizarlo, configurar una cuenta de servicio en el Programador de tareas y verificar la primera ejecucion.

Para ensayar restauracion, crear primero una base vacia y usar un directorio vacio:

```powershell
.\operacion\Restore.ps1 -BackupDirectory D:\Respaldos\NaturalTime\CARPETA -DefaultsFile C:\Privado\restore.cnf -TargetDatabase natural_time_ensayo -TargetDataDirectory C:\NaturalTime\ensayo
# Despues de la verificacion, repetir el comando con -Apply.
```

Se verifican hashes y destinos antes de escribir; una base o carpeta con datos se rechaza. El script no elimina ni sobrescribe bases existentes. Probar lectura de comprobantes, acceso e imagenes despues de restaurar.

## Mercado Pago y devoluciones online

Se conserva TEST por defecto. Para una cuenta real configurar `MP_AMBIENTE=PRODUCCION`, `MP_PUBLIC_KEY`, `MP_ACCESS_TOKEN` y `MP_ENABLED=true` en el entorno privado. La cuenta verificada debe ser peruana y corresponder al ambiente; cada intento guarda si es real o de prueba y rechaza respuestas de otro ambiente. Finalizar los intentos pendientes del ambiente anterior antes de cambiar.

No se activaron credenciales ni se ejecutaron cobros reales. Validar la cuenta, dominio y casos de pago con el proveedor antes de habilitar clientes. La reconciliacion consulta intentos en proceso desde el servidor; no depende de que el comprador mantenga abierta la pagina.

Al crear el pedido se reservan unidades durante 20 minutos. Al iniciar el cobro se retienen hasta confirmar o rechazar el pago; un rechazo libera la reserva y un reintento vuelve a comprobar disponibilidad. La entrega consume el stock fisico y libera la reserva. Las ventas generales, transferencias y produccion respetan las unidades comprometidas. Con lotes activos, solo se reservan unidades vigentes.

Un pedido con pago aprobado o en proceso no puede cancelarse simplemente cambiando su estado. En Operacion, el administrador puede solicitar el reembolso total de un pedido de Mercado Pago sin entregar. Se verifica orden, vendedor, ambiente e importe, se conserva una clave de idempotencia y solo se cancela/libera stock al confirmar el importe reembolsado. Un fallo de red mantiene el reembolso pendiente y se vuelve a consultar; no equivale a dinero devuelto. Las devoluciones parciales o de ventas ya entregadas requieren gestion contable y de inventario aparte. Los contracargos posteriores a pagos aprobados deben conciliarse con el proveedor.

Estos flujos se prueban con respuestas simuladas del proveedor. Antes de abrir al publico sigue siendo necesario comprobar dominio, credenciales, correo, migracion y restauracion con los servicios reales del negocio.

## Prueba de jornada antes de habilitar usuarios

En una copia de datos: contar inventario inicial; abrir caja con S/ 50; vender S/ 100 con efectivo S/ 40 y Yape S/ 60, recibiendo S/ 50; verificar vuelto S/ 10, detalle/PDF y stock; registrar ingreso S/ 10 y egreso S/ 5; el efectivo esperado debe ser S/ 95. Cerrar contando S/ 95 y comprobar diferencia cero. Repetir con una diferencia explicada, permisos restringidos y un intento de venta con stock insuficiente. Con lotes, comprobar consumo del proximo a vencer y rechazo de vencidos.

Probar ademas un pedido aprobado, un rechazo, perdida de conexion y dos entregas simultaneas; ensayar restauracion; revisar las alertas y registros. Usar primero una tienda y conciliar caja, ventas y stock diariamente antes de ampliar el uso.

## Verificacion automatica

```powershell
.\mvnw.cmd '-Dtest=!AccesoApplicationTests,!*Pagina*,!*IntegrationTest,!ModuleDesignReviewTest' test
node --test src/test/js/*.test.cjs
.\src\test\ps\operacion.test.ps1
```

El primer comando excluye las pruebas antiguas que dependen de la base local. Las nuevas pruebas `OperacionWebTest`, `OperacionPersistenciaTest` y `PedidoEntregaConcurrencyTest` usan bases H2 temporales. Las pruebas PowerShell simulan MySQL: verifican archivos, integridad y protecciones; no sustituyen un ensayo con el servidor real. El workflow de GitHub ejecuta estas verificaciones al actualizar el repositorio.

Referencias oficiales: [credenciales de Mercado Pago](https://www.mercadopago.com.pe/developers/en/docs/checkout-api-orders/resources/credentials), [paso a produccion](https://www.mercadopago.com.pe/developers/en/docs/checkout-api-orders/go-to-production), [reembolsos de Orders](https://www.mercadopago.com.pe/developers/en/reference/online-payments/checkout-api/refund-order/post), [sesiones en Spring Boot](https://docs.spring.io/spring-boot/3.5/reference/web/servlet.html), [respaldo MySQL](https://downloads.mysql.com/docs/mysql-backup-excerpt-8.0-en.pdf).

## Historial de cajas y descarga de ventas

En Ventas seleccionar **Historial de cajas**, o entrar a `/ventas/caja/historial`. Se muestran cajas abiertas y cerradas, con filtros por fecha, tienda y estado y paginacion. **Ver ventas** abre productos, comprobantes, cobros por medio (incluido pago mixto), ingresos/egresos, notas de credito y arqueo. **Excel** descarga todo lo registrado en esa caja, sin limitarse a una pagina de ventas.

El total de ventas se cuenta una sola vez por comprobante. Los importes de productos distribuyen descuentos, mientras las notas de credito se presentan por separado. Los cobros originales y los egresos de efectivo se conservan: una nota de credito no prueba por si sola un reembolso. Los arqueos historicos faltantes se muestran como no registrados.

Requiere acceso de lectura a Nueva Venta o Historial de Ventas. El administrador puede consultar todas las cajas; las cuentas de sucursal solo su sede; los otros trabajadores, las cajas que abrieron o de las que fueron responsables. Las restricciones se aplican tambien al enlace directo y a Excel.

## Ventas, reportes e ingresos

### Uso

- En Nueva Venta, abrir o seleccionar caja y pulsar Nueva Venta. Los productos se muestran en tarjetas y la compra a la derecha; en pantallas pequeñas se apilan.
- Registrar el código de barras en la creación o edición del producto. Los códigos son únicos y conservan ceros iniciales. Activar lector coloca el cursor en el campo; el lector USB/Bluetooth debe funcionar como teclado y terminar con Enter. No se usa cámara.
- Reportes detallados y acumulados · Excel abre `/ventas/reportes-detalle`. Elegir detalle, acumulado por producto o movimientos; filtrar marca, categoría, fechas y sucursal. Marca y categoría usan coincidencia exacta sin distinguir mayúsculas.
- Guardar fechas preferidas conserva el rango en el navegador. Usar fechas preferidas lo recupera y Consultar aplica los filtros.
- Excel descarga la vista seleccionada con los mismos filtros. En el detalle, el total del comprobante figura una sola vez y el importe por producto distribuye los descuentos. Los importes son de ventas originales; las notas de crédito se consultan por separado, no se deducen en estas dos vistas. Las ventas antiguas sin caja no se atribuyen a una sucursal.
- Compras y entradas manuales solicitan lote y fecha de vencimiento vigente. Los registros antiguos conservan estos campos vacíos. El lote se registra como dato del ingreso; no implementa selección automática de lotes al vender.
- El Excel de movimientos contiene entradas, salidas, cantidades, saldos anteriores/posteriores, usuario, lote y vencimiento cuando fueron registrados. También puede descargarse desde el historial de un producto.

### Inventario

Las nuevas ventas descuentan exclusivamente el inventario de la sucursal de la caja. Se bloquean los productos y existencias durante la transacción y se valida la cantidad acumulada por producto. Las devoluciones de estas ventas reponen la misma sucursal. Se mantiene el comportamiento histórico de las ventas anteriores; no se recalculan sus saldos. Los ingresos del almacén general sincronizan su existencia con el stock general.

### Activación y comprobaciones

Reiniciar la aplicación con los cambios. La configuración existente `spring.jpa.hibernate.ddl-auto=update` agrega los campos nuevos al arrancar: código de barras, lote, vencimiento y origen de stock de la venta. No se ejecutó una migración sobre la base de datos durante esta implementación.

Validación local: 24 pruebas Java de ventas, compras, inventario, reportes, Excel y validación de ingreso; una prueba JavaScript simula escaneo, ceros iniciales, dos productos y límite de stock. Se verificó el renderizado Thymeleaf del reporte. No se probó un lector físico ni una venta en la base de datos real.

Comandos desde `nuevop`:

```powershell
.\mvnw.cmd -q '-Dtest=VentaServiceTest,CompraServiceTest,InventarioServiceTest,ReporteVentasTest,ReporteTiendaTest,ExcelSimpleTest,IngresoValidatorTest' test
node src/test/js/venta-pos.test.cjs
```

## Caja por tienda y reportes

### Uso

1. Iniciar la aplicación con MySQL disponible. La configuración existente `spring.jpa.hibernate.ddl-auto=update` crea los campos y la tabla de caja al iniciar.
2. Se registran, si no existen sus códigos, Stand 03, Stand 33, Stand 37, Musas, Balta y Pedro Ruiz. Revisar las ubicaciones existentes antes de trabajar si ya estaban registradas con otros códigos.
3. En Usuarios, asignar a cada trabajador activo su ubicación de inventario. No se crearon nombres de trabajadores ficticios. Los administradores pueden elegir tienda; los demás usuarios, su tienda asignada.
4. Abrir Ventas → Nueva Venta. Elegir tienda, responsable, AM/PM y monto inicial en soles. Solo se permite una caja abierta por tienda. La caja pertenece a la sesión operativa del usuario que la abrió y persiste en la base de datos.
5. En los stands identificados por STAND-03, STAND-33 y STAND-37, el vendedor es automáticamente el responsable. En otras sucursales, elegir el vendedor activo en cada venta. Se conserva por separado el usuario que registró la operación.
6. Cerrar la caja seleccionada antes de abrir otro turno. Este cierre finaliza la sesión; no es un arqueo ni calcula diferencias de efectivo.
7. Desde el enlace del punto de venta abrir Ventas por vendedor y datos para compras. Requiere permiso para ver Historial de Ventas. La descarga produce un archivo XLSX con los mismos datos.

### Datos del reporte

- Mes y tienda aplican a ambos reportes. Proveedor y marca aplican a productos para compras.
- Las ventas por vendedor se muestran netas de las notas de crédito asociadas a los comprobantes del mes. No se configura ni aplica un porcentaje de comisión.
- Las ventas anteriores sin caja permanecen en el historial, pero no se asignan retrospectivamente a una tienda o vendedor.
- Stock: inventario registrado por ubicación, sumado para las ubicaciones permitidas seleccionadas. Para el almacén general se usa el stock de Producto. Las ventas nuevas asociadas a una caja descuentan el inventario de su sucursal; los flujos históricos conservan su comportamiento. Consultar la sección de ventas e inventario.
- Costo: última compra registrada, luego costo de ficha. Los costos faltantes quedan vacíos; cero se conserva como valor registrado. El modelo actual de compras no registra monedas ni tipos de cambio.
- Marca, unidad de medida y costo de ficha se completan en el formulario de productos. No se deducen de la descripción.

### Verificación

Compilación y pruebas sin dependencia de MySQL: `mvnw.cmd "-Dtest=!AccesoApplicationTests" test`.
JavaScript de caja, ventas y productos validado con `node --check`.
La prueba de contexto completo no pudo iniciar porque MySQL rechazó la conexión. No se verificó el flujo en navegador con base de datos.


### Ampliación: mercadería, producción y descuentos

- Productos: completar **Unidad master (unidades por caja)**. Es opcional para registros anteriores y debe ser un entero positivo; no convierte ni cambia el stock, que se expresa en unidades.
- Reporte de mercadería: ventas netas del mes en unidades y soles; stock actual; unidad master; último precio de compra; fecha de última compra; fecha de última venta efectiva; días de giro; total consumido en producción. La descarga Excel contiene las mismas columnas y resúmenes.
- Última compra y última venta se buscan en todo el historial, no solo en el mes elegido. Las compras actuales no contienen almacén: la fecha y el precio de compra son globales por producto. La fecha de última venta respeta la ubicación y omite ventas totalmente revertidas y productos totalmente devueltos.
- Días de giro = stock actual / (unidades netas vendidas / días base). En el mes actual se cuentan los días transcurridos en Lima; en meses anteriores, la duración completa del mes. Sin ventas no se calcula el indicador. Es cobertura estimada usando el stock actual, no el stock histórico al cierre del mes.
- Comparación RUC/DNI: número de comprobantes y ventas netas por documento del cliente. Se clasifica RUC por 11 dígitos y DNI por 8; otros documentos y clientes sin documento se muestran por separado. No cambia las reglas ni el tipo del comprobante emitido.
- Producción: abrir **Inventario → Uso en producción** en el menú (o el enlace del reporte). Seleccionar ubicación, insumo, responsable activo asignado a esa ubicación y cantidad en unidades. Se conserva también el usuario que registró el consumo. El registro descuenta stock de la ubicación en una transacción y rechaza stock insuficiente. En el almacén general se sincroniza con el stock de Producto. Los registros se suman por producto, ubicación y responsable en el mes seleccionado. El permiso para registrar es editar Gestión de Productos.
- Descuentos y Promociones: editar inicio y fin, incluida la última fecha. Diario y semanal sugieren un rango; se puede elegir Fechas personalizadas o modificar la fecha final. El servidor respeta el rango y rechaza un fin anterior al inicio.
- Al reiniciar con MySQL disponible, la configuración existente de actualización del esquema añade unidad_master y responsable_produccion_id. No se inventan valores para productos ni responsables históricos.

Se verificaron los cálculos, la generación Excel, las plantillas del reporte y producción, los permisos de acceso, el consumo de stock y la edición de fechas mediante pruebas automatizadas. La comprobación con MySQL y navegador sigue pendiente de disponer de la conexión de base de datos.

## Mercado Pago de prueba (Perú)

El checkout permite crear un pedido y probar tarjeta de crédito, débito o Yape.
El importe se toma del pedido en el servidor. El navegador tokeniza los datos con
MercadoPago.js: la aplicación no recibe números de tarjeta, CVV ni códigos OTP.

### Configuración

Configura estas variables antes de iniciar Spring Boot:

```text
MP_ENABLED=true
MP_TEST_PUBLIC_KEY=<Public Key de la aplicación de prueba>
MP_TEST_ACCESS_TOKEN=<Access Token del vendedor de prueba>
```

También puedes configurar las propiedades `app.mercadopago.enabled`,
`app.mercadopago.test-public-key` y `app.mercadopago.test-access-token` en
`application-secrets.properties` (ignorado por Git) o en
`~/.natural-time/mercadopago.properties`. Ambas claves deben corresponder a la
misma aplicación. La integración verifica `/users/me` y bloquea vendedores reales
y cuentas de países distintos de Perú. No compartas el Access Token.

### Prueba manual

1. Reinicia la aplicación, inicia sesión como cliente y agrega un producto al carrito.
2. Pulsa **Finalizar compra** en el carrito. Se abre la pasarela integrada de
   Mercado Pago. Elige entrega o recojo y pulsa **Continuar al pago** para preparar
   el pedido y mostrar tarjeta o Yape en la misma pantalla.
3. Para tarjeta utiliza los datos oficiales de prueba y un comprador distinto del vendedor.
4. Para Yape utiliza el celular `111111111` y el código `123456` para aprobación.
5. Comprueba el estado en **Mis pedidos → Ver pago de Mercado Pago**.
6. Prueba también un rechazo y **Intentar nuevamente**. El nuevo intento debe tener
   un identificador distinto; actualizar un intento conserva su clave de idempotencia.
7. Cierra la página durante un pago pendiente y vuelve a abrirla. Mientras el servidor
   siga funcionando, consulta hasta 20 pedidos pendientes por ciclo, cada 31 segundos.
   No requiere una URL pública ni webhook para este flujo local de pruebas.

Las respuestas se validan contra el vendedor, referencia, país, moneda (si viene
informada), importe e identificador de la orden. Las discrepancias quedan en
revisión. Un error de red conserva el intento para consultar o reenviar la misma
solicitud con la misma clave de idempotencia, sin crear otra compra.

La aprobación cambia `estadoPago` a `VERIFICADO` y registra la fecha de verificación.
Permite guardar el pedido como listo, notificarlo y entregarlo con el flujo normal
del sistema. La entrega genera la boleta y descuenta stock una sola vez. Los pedidos
anteriores con `MERCADOPAGO_PRUEBA` y `PRUEBA_APROBADA` siguen siendo compatibles.
La interfaz muestra nombres normales de pago y entrega; las credenciales del
proveedor continúan siendo de sandbox y no se habilitan cobros de producción.

Documentación oficial:
- [Tarjetas](https://www.mercadopago.com.pe/developers/es/docs/checkout-api-orders/payment-integration/websites/cards)
- [Yape](https://www.mercadopago.com.pe/developers/es/docs/checkout-api-orders/payment-integration/websites/yape)
- [Pruebas](https://www.mercadopago.com.pe/developers/es/docs/checkout-api-orders/integration-test)

## Diseño compartido de módulos

La identidad administrativa se define en `src/main/resources/static/css/admin-design.css`, cargada al final en 22 plantillas. Mantiene los estilos específicos de cada operación y las clases de estado de Bootstrap.

- Navegación verde oscuro, buscador por nombre o área, enlace a la página pública y módulo activo.
- Encabezados, paneles, tablas, formularios, botones y pestañas consistentes.
- Menú móvil con cierre, fondo, Escape y control del foco. Tablas desplazables con acceso por teclado.
- Panel inicial con resumen y accesos a operaciones.
- `customer-design.css` da continuidad visual a catálogo, compra, pedidos, registro y recuperación de acceso.
- Las pantallas de historial, reportes y edición de venta usan ahora la estructura compartida.

Verificación: renderizado HTTP correcto de 17 rutas administrativas con MockMvc y sesión de prueba; inspección visual de panel y clientes; búsqueda por grupo y menú móvil a 390 px. No se ejecutaron ventas ni cambios de registros durante la revisión visual.

Los cambios son de plantillas, estilos y navegación. No modifican contratos de formularios, controladores comerciales ni permisos. Reiniciar o recompilar la aplicación si se usa una distribución empaquetada. En desarrollo, las plantillas sin caché permiten ver los cambios al recargar.

## Referencias técnicas

### Migraciones, conciliación y verificaciones operativas

El esquema MySQL se versiona con Flyway en `src/main/resources/db/migration`. Hibernate debe usar `validate`; no uses `update` para modificar una instalación administrada con migraciones. V1 contiene el esquema inicial sin datos; V2 añade la trazabilidad de asignación de lotes históricos. No edites migraciones ya aplicadas: añade una versión nueva.

Antes de adoptar una base existente, crea y verifica un respaldo con los scripts de `operacion` y ensaya su restauración en una base vacía. En PowerShell 7, desde `nuevop`:

```powershell
# Primera adopción del esquema existente: comprueba columnas, tipos y nulabilidad.
./operacion/Migrate.ps1 -Database nombre_de_la_base -AdoptExisting
# Base vacía o siguientes actualizaciones.
./operacion/Migrate.ps1 -Database nombre_de_la_base
```

El script usa la configuración privada de conexión del proyecto. El modo de adopción es explícito; no activa `baseline-on-migrate` ni permite `clean`. La comprobación inicial de columnas no sustituye una revisión de índices, claves y datos ni la prueba de restauración.

En **Operación → Preparar lotes por sede**, registra las cantidades y sedes comprobadas físicamente. La preparación no cambia el stock físico ni borra los lotes históricos. Mantén `LOTES_ENABLED=false` hasta conciliar las diferencias; el arranque comprueba la conciliación cuando se activa el control. No asignes sedes por suposición.

`operacion/Backup-Daily.ps1` guarda los respaldos y `ultimo-respaldo.json` en `%LOCALAPPDATA%/NaturalTime/respaldos-diarios`; la configuración privada reside en `%LOCALAPPDATA%/NaturalTime/config/backup.cnf`. La automatización local está programada a las 02:00 de Lima y requiere el equipo y Codex disponibles. No elimina respaldos anteriores; revisa periódicamente espacio y restauración.

Las pruebas de navegador usan H2 y usuarios temporales, sin la base comercial ni pagos o correo reales:

```powershell
npm ci
npx playwright install chromium
$env:E2E_PASSWORD = 'E2E-' + [guid]::NewGuid().ToString('N')
npx playwright test
node --test src/test/js/*.test.cjs
```

Las verificaciones externas están desactivadas en la suite habitual. El envío SMTP real queda pendiente por decisión del usuario tras el rechazo de las credenciales. El panel de integraciones permite verificar la cuenta de Mercado Pago de pruebas sin cobrar; esta comprobación no equivale a completar una compra de extremo a extremo.

Los DTO utilizados por ventas y compras están en `com.example.acceso.dto`. Se retiraron las clases de cliente sin referencias (`ClienteDTO`, `ClienteDAO`, `ClienteDAOImpl`). Los servicios conservan las reglas de negocio y los repositorios el acceso a datos.

Referencias: [Flyway baseline](https://documentation.red-gate.com/flyway/reference/commands/baseline), [pruebas con Playwright](https://playwright.dev/docs/intro).

#### Reference Documentation
For further reference, please consider the following sections:

* [Official Apache Maven documentation](https://maven.apache.org/guides/index.html)
* [Spring Boot Maven Plugin Reference Guide](https://docs.spring.io/spring-boot/3.5.5/maven-plugin)
* [Create an OCI image](https://docs.spring.io/spring-boot/3.5.5/maven-plugin/build-image.html)
* [Spring Web](https://docs.spring.io/spring-boot/3.5.5/reference/web/servlet.html)
* [Spring Data JPA](https://docs.spring.io/spring-boot/3.5.5/reference/data/sql.html#data.sql.jpa-and-spring-data)
* [Thymeleaf](https://docs.spring.io/spring-boot/3.5.5/reference/web/servlet.html#web.servlet.spring-mvc.template-engines)

#### Guides
The following guides illustrate how to use some features concretely:

* [Building a RESTful Web Service](https://spring.io/guides/gs/rest-service/)
* [Serving Web Content with Spring MVC](https://spring.io/guides/gs/serving-web-content/)
* [Building REST services with Spring](https://spring.io/guides/tutorials/rest/)
* [Accessing Data with JPA](https://spring.io/guides/gs/accessing-data-jpa/)
* [Accessing data with MySQL](https://spring.io/guides/gs/accessing-data-mysql/)
* [Handling Form Submission](https://spring.io/guides/gs/handling-form-submission/)

#### Maven Parent overrides

Due to Maven's design, elements are inherited from the parent POM to the project POM.
While most of the inheritance is fine, it also inherits unwanted elements like `<license>` and `<developers>` from the parent.
To prevent this, the project POM contains empty overrides for these elements.
If you manually switch to a different parent and actually want the inheritance, you need to remove those overrides.

# Verificación del proyecto — 8 de noviembre de 2026

- Servidor local: http://localhost:8080. Inicio, catálogo, login y registro respondieron HTTP 200; API administrativa sin sesión respondió 401.
- Java: 198 casos registrados, 196 aprobados y 2 externos omitidos. Se repitieron los cuatro casos de OperacionWebTest tras corregir la plantilla del historial; sin fallos ni errores en los informes finales.
- JavaScript: 14 pruebas aprobadas.
- Navegador: 6 pruebas aprobadas, escritorio y Pixel 7. Incluyen páginas públicas sin desbordamiento horizontal, rechazo de APIs sin permisos y apertura de caja, venta en efectivo, cierre con arqueo e historial. Usan H2 y datos ficticios, no la base comercial.
- Respaldo/restauración: pruebas de integridad y protección de destinos ocupados aprobadas. Respaldo diario ejecutado: ultimo-respaldo.json OK y manifest.json presente.
- Migraciones: probadas sobre copia restaurada y base vacía; segunda ejecución sin migraciones pendientes. Base principal adoptada en V1 y actualizada a V2; se conservan los 42 lotes históricos.
- Paquete de producción: compilado en directorio aislado, con migraciones y sin application.properties ni application-secrets.properties.

## Cambios

Permisos centralizados de módulos y APIs; normalización de nombres de permisos; respuestas HTTP de errores y validaciones de compras; DTO de ventas/compras organizados en dto; eliminación de las clases de cliente sin uso; preparación y trazabilidad de lotes por sede; comprobaciones administrativas de integraciones; migraciones Flyway; respaldo diario a las 02:00 de Lima; pruebas de navegador integradas en CI; ajustes de controles móviles y texto del historial.

## Pendientes externos y operativos

- Envío SMTP real: la comprobación autorizada del 2 de diciembre de 2026 fue rechazada por Gmail. Se quitaron los espacios separadores de la clave privada y se verificó nuevamente, sin enviar mensajes. Hace falta una contraseña de aplicación válida y confirmar la recepción antes de la entrega operativa.
- Mercado Pago: comprobación de cuenta sandbox realizada, sin cobros. La compra completa con el proveedor no está verificada de extremo a extremo.
- Lotes: la herramienta está disponible, pero falta asignar cantidades y sedes reales y conciliar antes de activar LOTES_ENABLED. No se inventaron asignaciones.
- Respaldo programado: las herramientas de entrega permiten usar systemd o el Programador de tareas sin Codex. Instalar y verificar el horario en el equipo definitivo, conservar copias fuera del equipo y comprobar periódicamente su restauración.
