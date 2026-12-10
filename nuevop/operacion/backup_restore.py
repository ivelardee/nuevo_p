"""Respaldo y restauracion de MySQL y archivos; compatible con Windows y Linux."""
import argparse
from datetime import datetime, timezone
import hashlib
import json
import os
from pathlib import Path, PurePosixPath
import re
import shutil
import subprocess
import sys
import uuid

FOLDERS = ('imagenes', 'contenido-inicio')

def no_links(path):
    path = path.absolute()
    for part in (path, *path.parents):
        if part.is_symlink() or (hasattr(part, 'is_junction') and part.is_junction()):
            raise ValueError('No se permiten enlaces en las rutas de datos.')
    return path.resolve()

def files(path):
    for item in path.rglob('*'):
        no_links(item)
        if item.is_file():
            yield item

def digest(path):
    with path.open('rb') as stream:
        return hashlib.file_digest(stream, 'sha256').hexdigest()

def database_name(name):
    if not re.fullmatch(r'[A-Za-z0-9_]+', name):
        raise ValueError('Nombre de base no valido.')
    return name

def run(command, **kwargs):
    result = subprocess.run(command, stdout=subprocess.PIPE, stderr=subprocess.PIPE, **kwargs)
    if result.returncode:
        raise RuntimeError('Fallo el cliente MySQL; revisar acceso, permisos y espacio. No se muestra su salida privada.')
    return result.stdout.decode('utf-8', errors='replace').strip()

def backup(defaults, database, data, destination, dump='mysqldump'):
    database_name(database)
    defaults = defaults.resolve(strict=True)
    data, destination = no_links(data), no_links(destination)
    if not data.is_dir():
        raise ValueError('El directorio de datos debe existir.')
    if destination == data or data in destination.parents:
        raise ValueError('Guardar el respaldo fuera del directorio de datos.')
    # Validar todo el arbol antes de copiar.
    for folder in FOLDERS:
        source = data / folder
        if source.exists():
            no_links(source)
            list(files(source))
    stamp = datetime.now(timezone.utc).strftime('%Y%m%dT%H%M%SZ')
    target = destination / f'{database}-{stamp}-{uuid.uuid4().hex[:8]}'
    target.mkdir(parents=True, mode=0o700)
    sql = target / 'database.sql'
    run([dump, '--defaults-extra-file=' + str(defaults), '--single-transaction', '--skip-lock-tables',
         '--routines', '--events', '--triggers', '--hex-blob', '--default-character-set=utf8mb4',
         '--no-tablespaces', '--set-gtid-purged=OFF', '--skip-add-drop-table', '--result-file=' + str(sql), database])
    if not sql.is_file() or not sql.stat().st_size:
        raise ValueError('El volcado esta vacio; el respaldo no es utilizable.')
    for folder in FOLDERS:
        if (data / folder).exists():
            shutil.copytree(data / folder, target / 'files' / folder)
    manifest = {'version': 1, 'database': database, 'createdUtc': datetime.now(timezone.utc).isoformat(),
                'files': [{'path': item.relative_to(target).as_posix(), 'sha256': digest(item)} for item in sorted(files(target))]}
    (target / 'manifest.json').write_text(json.dumps(manifest, indent=2), encoding='utf-8')
    return target

def verify(backup_dir):
    root = no_links(backup_dir)
    no_links(root / 'manifest.json')
    manifest = json.loads((root / 'manifest.json').read_text(encoding='utf-8-sig'))
    if manifest.get('version') != 1:
        raise ValueError('Version de respaldo no admitida.')
    known = set()
    for entry in manifest['files']:
        name = entry['path']
        relative = PurePosixPath(name)
        if (not isinstance(name, str) or '\\' in name or ':' in name or relative.is_absolute()
            or '..' in relative.parts or str(relative) != name
            or (name != 'database.sql' and not any(name.startswith('files/' + folder + '/') for folder in FOLDERS))):
            raise ValueError('Ruta no admitida en el manifiesto.')
        item = no_links(root / name)
        if root not in item.parents or item in known or not item.is_file() or digest(item) != entry['sha256']:
            raise ValueError('Archivo ausente, duplicado o alterado en el respaldo.')
        known.add(item)
    if root / 'database.sql' not in known:
        raise ValueError('Falta el volcado SQL.')
    if set(files(root)) != known | {root / 'manifest.json'}:
        raise ValueError('Hay archivos fuera del manifiesto.')
    return root

def restore(backup_dir, defaults, database, data, mysql='mysql', apply=False):
    database_name(database)
    root = verify(backup_dir)
    defaults = defaults.resolve(strict=True)
    target = no_links(data)
    if root == target or root in target.parents or target in root.parents:
        raise ValueError('El destino debe estar separado del respaldo.')
    if target.exists() and (not target.is_dir() or any(target.iterdir())):
        raise ValueError('El directorio destino debe estar vacio.')
    command = [mysql, '--defaults-extra-file=' + str(defaults), '--default-character-set=utf8mb4', '--database=' + database]
    count = run(command + ['--batch', '--skip-column-names', '--execute=SELECT COUNT(*) FROM information_schema.tables WHERE table_schema=DATABASE()'])
    if count != '0':
        raise ValueError('La base destino debe existir y estar vacia; no se sobrescribira.')
    if not apply:
        return 'Respaldo y destino verificados. Agregar --apply para restaurar.'
    with (root / 'database.sql').open('rb') as stream:
        run(command, stdin=stream)
    target.mkdir(parents=True, exist_ok=True)
    for folder in FOLDERS:
        if (root / 'files' / folder).exists():
            shutil.copytree(root / 'files' / folder, target / folder)
    return 'Base y archivos restaurados. Verificar la aplicacion antes de usarlos.'

def main():
    if os.name != 'nt':
        os.umask(0o077)
    parser = argparse.ArgumentParser(description=__doc__)
    sub = parser.add_subparsers(dest='action', required=True)
    back = sub.add_parser('backup')
    back.add_argument('--destination', type=Path, required=True)
    back.add_argument('--dump', default='mysqldump')
    rest = sub.add_parser('restore')
    rest.add_argument('--backup', type=Path, required=True)
    rest.add_argument('--mysql', default='mysql')
    rest.add_argument('--apply', action='store_true')
    for command in (back, rest):
        command.add_argument('--defaults-file', type=Path, required=True)
        command.add_argument('--database', required=True)
        command.add_argument('--data', type=Path, required=True)
    check = sub.add_parser('verify')
    check.add_argument('--backup', type=Path, required=True)
    args = parser.parse_args()
    if args.action == 'backup':
        print(backup(args.defaults_file, args.database, args.data, args.destination, args.dump))
    elif args.action == 'restore':
        print(restore(args.backup, args.defaults_file, args.database, args.data, args.mysql, args.apply))
    else:
        verify(args.backup)
        print('Integridad del respaldo verificada.')

if __name__ == '__main__':
    try:
        main()
    except (ValueError, KeyError, OSError, RuntimeError) as error:
        sys.exit(str(error))
