"""Comprueba el JAR con MySQL de ensayo; no instala ni despliega la aplicación."""
import argparse
import os
from pathlib import Path
import secrets
import socket
import subprocess
import tempfile
import time
import urllib.error
import urllib.request
from urllib.parse import urlsplit

def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--jar',required=True)
    parser.add_argument('--db-url',required=True)
    parser.add_argument('--db-user',default='natural_time')
    args=parser.parse_args()
    if not urlsplit(args.db_url.removeprefix('jdbc:')).path.endswith('_ensayo'):
        parser.error('Usar exclusivamente una base aislada terminada en _ensayo.')
    password=os.environ.get('SMOKE_DB_PASSWORD')
    if not password: parser.error('Falta SMOKE_DB_PASSWORD.')
    with socket.socket() as listener:
        listener.bind(('127.0.0.1',0));port=listener.getsockname()[1]
    with tempfile.TemporaryDirectory(prefix='natural-time-ci-mysql-') as temporal:
        base=Path(temporal);(base/'data').mkdir();(base/'logs').mkdir()
        env=os.environ.copy()
        for key in list(env):
            if key.startswith(('SPRING_DATASOURCE_','SPRING_JPA_','SPRING_FLYWAY_','SPRING_APPLICATION_JSON','JAVA_TOOL_OPTIONS','JDK_JAVA_OPTIONS')):
                del env[key]
        env.update(SPRING_PROFILES_ACTIVE='prod', DB_URL=args.db_url, DB_USER=args.db_user, DB_PASSWORD=password,
                   APP_DATA_DIR=str(base/'data'), APP_LOG_DIR=str(base/'logs'), PORT=str(port),
                   MAIL_HOST='smtp.example.invalid',MAIL_USERNAME='test@example.invalid',MAIL_PASSWORD=secrets.token_hex(20),
                   ADMIN_INITIAL_EMAIL='admin@example.invalid',ADMIN_INITIAL_PASSWORD=secrets.token_urlsafe(30),MP_ENABLED='false')
        with (base/'startup.log').open('wb') as log:
            process=subprocess.Popen(['java','-jar',str(Path(args.jar).resolve())],cwd=base,env=env,stdout=log,stderr=subprocess.STDOUT)
            try:
                deadline=time.monotonic()+180
                while time.monotonic()<deadline:
                    if process.poll() is not None: raise RuntimeError('La aplicación no pudo arrancar.')
                    try:
                        response=urllib.request.urlopen(f'http://127.0.0.1:{port}/login',timeout=3)
                        assert response.status==200
                        cookie=response.headers.get('Set-Cookie','')
                        assert 'Secure' in cookie and 'HttpOnly' in cookie
                        assert response.headers.get('X-Content-Type-Options')=='nosniff'
                        break
                    except (urllib.error.URLError,TimeoutError): time.sleep(1)
                else: raise RuntimeError('Se agotó el tiempo de arranque.')
                request=urllib.request.Request(f'http://127.0.0.1:{port}/ventas/caja/historial',headers={'Accept':'application/json'})
                try:
                    urllib.request.urlopen(request,timeout=5)
                    raise AssertionError('Se permitió acceso anónimo al historial.')
                except urllib.error.HTTPError as error: assert error.code==401
                print('MySQL: migraciones, esquema, login y protección de acceso verificados.')
            except Exception:
                print((base/'startup.log').read_text(errors='replace')[-12000:])
                raise
            finally:
                process.terminate()
                try: process.wait(timeout=40)
                except subprocess.TimeoutExpired: process.kill();process.wait()

if __name__=='__main__': main()
