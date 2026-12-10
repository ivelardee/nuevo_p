"""Inspección del JAR sin mostrar el contenido de propiedades privadas."""
import hashlib
from pathlib import Path, PurePosixPath
import sys
import zipfile

def verificar(ruta):
    with zipfile.ZipFile(ruta) as jar:
        nombres=jar.namelist()
        prohibidos={'application.properties','application-secrets.properties','application-e2e.properties'}
        for nombre in nombres:
            archivo=PurePosixPath(nombre).name
            if archivo in prohibidos or archivo.endswith(('.pem','.key','.p12','.pfx','.jks')) or archivo.startswith('.env'):
                raise ValueError('El paquete incluye configuración local o una clave privada: '+nombre)
        for nombre in ('application-prod.properties','db/migration/V1__esquema_inicial.sql','db/migration/V2__conciliacion_lotes.sql','db/migration/V3__ip_eventos_auditoria.sql','com/example/acceso/config/ProductionSafetyChecks.class','com/example/acceso/controller/ActividadController.class','com/example/acceso/service/RegistroClienteService.class'):
            if 'BOOT-INF/classes/'+nombre not in nombres:
                raise ValueError('Falta un recurso de producción: '+nombre)
        if any('/com/example/acceso/e2e/' in nombre for nombre in nombres):
            raise ValueError('El paquete contiene utilidades de pruebas.')
    with Path(ruta).open('rb') as stream:
        return hashlib.file_digest(stream,'sha256').hexdigest()

if __name__=='__main__':
    try:
        print(verificar(sys.argv[1]))
    except (ValueError,OSError,zipfile.BadZipFile) as error:
        sys.exit(str(error))
