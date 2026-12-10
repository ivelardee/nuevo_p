"""Arranca el JAR con configuracion privada explicita; nunca ejecuta el archivo env."""
import argparse
import importlib.util
import os
from pathlib import Path
import re
import subprocess
import sys

ALLOWED = set('SPRING_PROFILES_ACTIVE PORT DB_URL DB_USER DB_PASSWORD APP_DATA_DIR APP_LOG_DIR ADMIN_INITIAL_EMAIL ADMIN_INITIAL_PASSWORD TWO_FACTOR_ENABLED MAIL_HOST MAIL_PORT MAIL_USERNAME MAIL_PASSWORD SMS_BASE_URL SMS_API_KEY SMS_SENDER MP_ENABLED MP_AMBIENTE MP_PUBLIC_KEY MP_ACCESS_TOKEN MP_TEST_ACCESS_TOKEN APIINTI_TOKEN LOTES_ENABLED'.split())

def read_environment(path):
    values = {}
    for number, line in enumerate(path.read_text(encoding='utf-8-sig').splitlines(), 1):
        line = line.strip()
        if not line or line.startswith('#'):
            continue
        key, separator, value = line.partition('=')
        key, value = key.strip(), value.strip()
        if not separator or key not in ALLOWED or key in values:
            raise ValueError(f'Variable no admitida o duplicada en linea {number}.')
        if value.startswith(('"', "'")):
            if len(value) < 2 or value[-1] != value[0]:
                raise ValueError(f'Comillas incompletas en linea {number}.')
            value = value[1:-1]
        values[key] = value
    for key in ('DB_URL', 'DB_USER', 'DB_PASSWORD', 'APP_DATA_DIR', 'APP_LOG_DIR', 'MAIL_HOST', 'MAIL_USERNAME', 'MAIL_PASSWORD'):
        if not values.get(key) or 'CONFIGURAR' in values[key].upper():
            raise ValueError('Falta configurar ' + key + '.')
    if values.get('SPRING_PROFILES_ACTIVE', 'prod') != 'prod':
        raise ValueError('Este iniciador requiere el perfil prod.')
    if values['DB_USER'].lower() == 'root' or not values['DB_URL'].startswith('jdbc:mysql://'):
        raise ValueError('Configurar MySQL con una cuenta propia, distinta de root.')
    for key in ('APP_DATA_DIR', 'APP_LOG_DIR'):
        if not Path(values[key]).is_absolute():
            raise ValueError(key + ' debe ser una ruta absoluta.')
    for key in ('TWO_FACTOR_ENABLED', 'MP_ENABLED', 'LOTES_ENABLED'):
        if values.get(key, 'false') not in ('true', 'false'):
            raise ValueError(key + ' debe ser true o false.')
    for key, default in (('PORT', '8080'), ('MAIL_PORT', '587')):
        if not re.fullmatch(r'\d{1,5}', values.get(key, default)) or not 1 <= int(values.get(key, default)) <= 65535:
            raise ValueError('Puerto invalido: ' + key)
    if values.get('MP_ENABLED') == 'true' and (not values.get('MP_PUBLIC_KEY') or not values.get('MP_ACCESS_TOKEN')):
        raise ValueError('Faltan credenciales de Mercado Pago.')
    values['SPRING_PROFILES_ACTIVE'] = 'prod'
    return values

def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--env', type=Path, required=True)
    parser.add_argument('--jar', type=Path, required=True)
    parser.add_argument('--check', action='store_true', help='Verificar sin arrancar ni conectar a servicios.')
    args = parser.parse_args()
    values = read_environment(args.env)
    spec = importlib.util.spec_from_file_location('verify_production', Path(__file__).with_name('verify-production.py'))
    verifier = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(verifier)
    verifier.verificar(args.jar)
    if args.check:
        print('Configuracion y JAR verificados. No se probaron credenciales ni servicios externos.')
        return 0
    env = {key: value for key, value in os.environ.items()
           if not key.upper().startswith(('SPRING_', 'SERVER_', 'APP_', 'FILE_', 'LOGGING_'))
           and key.upper() not in ('JAVA_TOOL_OPTIONS', 'JDK_JAVA_OPTIONS', '_JAVA_OPTIONS')}
    env.update(values)
    for key in ('APP_DATA_DIR', 'APP_LOG_DIR'):
        Path(values[key]).mkdir(parents=True, exist_ok=True)
    command = ['java', '-jar', str(args.jar.resolve())]
    # En systemd Java recibe directamente las senales de parada.
    if os.name != 'nt':
        os.execvpe(command[0], command, env)
    return subprocess.call(command, env=env, cwd=args.jar.resolve().parent)

if __name__ == '__main__':
    try:
        sys.exit(main())
    except (ValueError, OSError) as error:
        sys.exit(str(error))
