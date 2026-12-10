"""Empaqueta el JAR inspeccionado y una lista explicita de archivos publicos."""
from pathlib import Path
import hashlib
import sys
import zipfile
import importlib.util

PUBLIC_FILES = (
    'prod.env.example', 'nginx.conf.example',
    'operacion/start-production.py', 'operacion/backup_restore.py',
    'operacion/verify-production.py', 'operacion/Backup.ps1', 'operacion/Restore.ps1',
)

def package(project, output, check=False):
    missing = [name for name in PUBLIC_FILES if not (project / name).is_file()]
    if missing:
        raise ValueError('Faltan archivos de entrega: ' + ', '.join(missing))
    if check:
        print('Archivos de entrega completos.')
        return
    spec = importlib.util.spec_from_file_location('verify_production', project / 'operacion/verify-production.py')
    verifier = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(verifier)
    jar = output / 'acceso-0.0.1-SNAPSHOT.jar'
    sha = verifier.verificar(jar)
    (output / 'SHA256SUMS').write_text(sha + '  ' + jar.name + '\n', encoding='ascii')
    archive = output / 'natural-time-entrega.zip'
    temporary = output / 'natural-time-entrega.zip.tmp'
    try:
        with zipfile.ZipFile(temporary, 'w', zipfile.ZIP_DEFLATED) as zipped:
            for name in (jar.name, 'SHA256SUMS'):
                zipped.write(output / name, name)
            for name in PUBLIC_FILES:
                zipped.write(project / name, name)
        temporary.replace(archive)
    finally:
        temporary.unlink(missing_ok=True)
    with archive.open('rb') as stream:
        digest = hashlib.file_digest(stream, 'sha256').hexdigest()
    (output / (archive.name + '.sha256')).write_text(digest + '  ' + archive.name + '\n', encoding='ascii')
    print('Paquete de entrega: ' + str(archive))

if __name__ == '__main__':
    try:
        package(Path(sys.argv[1]).resolve(), Path(sys.argv[2]).resolve(), '--check' in sys.argv[3:])
    except (ValueError, OSError, zipfile.BadZipFile) as error:
        sys.exit(str(error))
