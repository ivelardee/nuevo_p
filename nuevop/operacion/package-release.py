"""Empaqueta únicamente el JAR inspeccionado y los archivos públicos de despliegue."""
from pathlib import Path
import hashlib
import sys
import zipfile

project=Path(sys.argv[1]).resolve()
output=Path(sys.argv[2]).resolve()
archivo=output/'natural-time-vps.zip'
with zipfile.ZipFile(archivo,'w',zipfile.ZIP_DEFLATED) as zip:
    for nombre in ('acceso-0.0.1-SNAPSHOT.jar','SHA256SUMS'):
        zip.write(output/nombre,nombre)
    for nombre in ('prod.env.example','nginx.conf.example'):
        zip.write(project/nombre,nombre)
    zip.write(project/'deploy'/'VALIDACION.md','deploy/VALIDACION.md')
    for ruta in sorted((project/'deploy'/'linux').rglob('*')):
        if ruta.is_file() and '__pycache__' not in ruta.parts and ruta.suffix != '.pyc':
            zip.write(ruta,ruta.relative_to(project).as_posix())
with archivo.open('rb') as stream:
    sha=hashlib.file_digest(stream,'sha256').hexdigest()
(output/'natural-time-vps.zip.sha256').write_text(sha+'  natural-time-vps.zip\n')
print('Paquete VPS: '+str(archivo))
