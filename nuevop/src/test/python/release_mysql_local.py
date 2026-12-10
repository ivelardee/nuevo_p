"""Ensayo opt-in de JAR y restauracion en bases NUEVAS de MySQL local.

Requiere PyMySQL, clientes MySQL y credenciales locales con CREATE DATABASE/USER.
No lee ni escribe tablas de la base comercial. Elimina solo sus bases y cuenta
temporales al terminar; nunca muestra las credenciales.
"""
import argparse
import importlib.util
import json
import os
from pathlib import Path
import re
import secrets
import subprocess
import sys
import tempfile
from urllib.parse import urlsplit
import uuid
import pymysql

PROJECT = Path(__file__).resolve().parents[3]

def properties():
    values = {}
    for file in (PROJECT / 'src/main/resources/application.properties', PROJECT / 'application-secrets.properties'):
        if file.exists():
            for line in file.read_text(encoding='utf-8-sig').splitlines():
                if line.strip().startswith('spring.datasource.') and '=' in line:
                    key, value = line.split('=', 1)
                    values[key.strip()] = value.strip()
    def resolve(value):
        match = re.fullmatch(r'\$\{([^}:]+)(?::(.*))?\}', value)
        return os.environ.get(match[1], match[2] or '') if match else value
    return {key: resolve(value) for key, value in values.items()}

def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--jar', type=Path, required=True)
    parser.add_argument('--mysql-bin', type=Path, required=True)
    args = parser.parse_args()
    props = properties()
    url = urlsplit(props.get('spring.datasource.url', '').removeprefix('jdbc:'))
    if url.scheme != 'mysql' or url.hostname not in ('localhost', '127.0.0.1'):
        raise ValueError('Solo se admite MySQL local.')
    conn = pymysql.connect(host=url.hostname, port=url.port or 3306,
                           user=props['spring.datasource.username'], password=props['spring.datasource.password'],
                           autocommit=True, connect_timeout=10)
    suffix = uuid.uuid4().hex[:12]
    dbs = [f'nt_release_{suffix}_ensayo', f'nt_restore_{suffix}_ensayo']
    user = 'nt_delivery_' + suffix
    password = secrets.token_hex(24)
    created, user_created = [], False
    report = {'datosComercialesTocados': False, 'basesTemporalesEliminadas': False}
    spec = importlib.util.spec_from_file_location('backup_restore', PROJECT / 'operacion/backup_restore.py')
    backup = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(backup)
    try:
        with conn.cursor() as cursor:
            cursor.execute('SELECT VERSION()')
            report['mysql'] = cursor.fetchone()[0]
            for database in dbs:
                if not re.fullmatch(r'nt_(release|restore)_[a-f0-9]{12}_ensayo', database):
                    raise ValueError('Nombre temporal invalido.')
                cursor.execute(f'CREATE DATABASE `{database}` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci')
                created.append(database)
            cursor.execute('CREATE USER %s@%s IDENTIFIED BY %s', (user, 'localhost', password))
            user_created = True
            for database in dbs:
                cursor.execute(f'GRANT ALL PRIVILEGES ON `{database}`.* TO %s@%s', (user, 'localhost'))
        with tempfile.TemporaryDirectory(prefix='nt-delivery-mysql-') as temporary:
            root = Path(temporary)
            env = os.environ.copy()
            env['SMOKE_DB_PASSWORD'] = password
            command = [sys.executable, str(PROJECT / 'src/test/python/mysql_smoke.py'), '--jar', str(args.jar.resolve()),
                       '--db-url', f'jdbc:mysql://127.0.0.1:{url.port or 3306}/{dbs[0]}', '--db-user', user]
            result = subprocess.run(command, cwd=PROJECT, env=env, stdout=subprocess.PIPE, stderr=subprocess.STDOUT)
            # Solo un registro de ensayo sin credenciales privadas ni datos comerciales.
            (PROJECT / 'target/entrega-mysql-arranque.log').write_bytes(result.stdout)
            if result.returncode:
                raise RuntimeError('El arranque de ensayo fallo; consultar target/entrega-mysql-arranque.log.')
            report['jarProduccionArranca'] = True
            # Reiniciar la misma base verifica tambien que Flyway no repita migraciones.
            result = subprocess.run(command, cwd=PROJECT, env=env, stdout=subprocess.PIPE, stderr=subprocess.STDOUT)
            if result.returncode:
                (PROJECT / 'target/entrega-mysql-reinicio.log').write_bytes(result.stdout)
                raise RuntimeError('Fallo el reinicio del JAR contra la base de ensayo.')
            report['reinicioSinMigracionesPendientes'] = True
            with conn.cursor() as cursor:
                cursor.execute(f'CREATE TABLE `{dbs[0]}`.prueba_respaldo (id INT PRIMARY KEY, nombre VARCHAR(80), cantidad DECIMAL(10,2))')
                cursor.execute(f'INSERT INTO `{dbs[0]}`.prueba_respaldo VALUES (1,%s,12.50)', ('Producto ficticio con ñ',))
                cursor.execute(f'SELECT version FROM `{dbs[0]}`.flyway_schema_history WHERE success=1 ORDER BY installed_rank')
                report['migraciones'] = [row[0] for row in cursor.fetchall()]
            data = root / 'data'
            (data / 'imagenes').mkdir(parents=True)
            (data / 'contenido-inicio').mkdir()
            (data / 'imagenes/prueba.txt').write_text('imagen ficticia', encoding='utf-8')
            (data / 'contenido-inicio/contenido.json').write_text('{"titulo":"ensayo"}', encoding='utf-8')
            config = root / 'client.cnf'
            config.write_text(f'[client]\nhost=127.0.0.1\nport={url.port or 3306}\nuser={user}\npassword={password}\n', encoding='utf-8')
            ext = '.exe' if os.name == 'nt' else ''
            source = backup.backup(config, dbs[0], data, root / 'backups', str(args.mysql_bin / ('mysqldump' + ext)))
            target = root / 'restored'
            mysql = str(args.mysql_bin / ('mysql' + ext))
            backup.restore(source, config, dbs[1], target, mysql, apply=False)
            if target.exists():
                raise AssertionError('La comprobacion modifico el destino.')
            backup.restore(source, config, dbs[1], target, mysql, apply=True)
            with conn.cursor() as cursor:
                cursor.execute(f'SELECT id,nombre,cantidad FROM `{dbs[1]}`.prueba_respaldo')
                row = cursor.fetchone()
                assert row[0] == 1 and row[1] == 'Producto ficticio con ñ' and str(row[2]) == '12.50'
                cursor.execute(f'SHOW TABLES FROM `{dbs[0]}`')
                tables = [row[0] for row in cursor.fetchall()]
                for table in tables:
                    escaped = table.replace('`', '``')
                    cursor.execute(f'SELECT COUNT(*) FROM `{dbs[0]}`.`{escaped}`')
                    before = cursor.fetchone()[0]
                    cursor.execute(f'SELECT COUNT(*) FROM `{dbs[1]}`.`{escaped}`')
                    assert cursor.fetchone()[0] == before
                report['tablasRestauradas'] = len(tables)
            assert (target / 'imagenes/prueba.txt').read_bytes() == (data / 'imagenes/prueba.txt').read_bytes()
            assert (target / 'contenido-inicio/contenido.json').read_bytes() == (data / 'contenido-inicio/contenido.json').read_bytes()
            report['respaldoRestauracionReal'] = True
            try:
                backup.restore(source, config, dbs[1], root / 'otro', mysql, apply=True)
            except ValueError:
                report['destinoOcupadoProtegido'] = True
            else:
                raise AssertionError('No se rechazo una base ocupada.')
    finally:
        try:
            with conn.cursor() as cursor:
                for database in created:
                    cursor.execute(f'DROP DATABASE `{database}`')
                if user_created:
                    cursor.execute('DROP USER %s@%s', (user, 'localhost'))
            report['basesTemporalesEliminadas'] = True
        finally:
            conn.close()
            (PROJECT / 'target/entrega-mysql-evidencia.json').write_text(json.dumps(report, indent=2), encoding='utf-8')
    print(json.dumps(report, indent=2))

if __name__ == '__main__':
    try:
        main()
    except Exception as error:
        print('Ensayo incompleto: ' + type(error).__name__ + '. Revisar los registros de entrega.', file=sys.stderr)
        sys.exit(1)
