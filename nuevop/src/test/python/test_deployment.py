import importlib.util
import json
from pathlib import Path
import tempfile
import unittest
from unittest.mock import patch

PROJECT = Path(__file__).resolve().parents[3]
def load(name, filename):
    spec = importlib.util.spec_from_file_location(name, PROJECT / 'operacion' / filename)
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module
backup = load('backup_restore', 'backup_restore.py')
start = load('start_production', 'start-production.py')

class DeploymentTest(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory(prefix='natural-time-tools-test-')
        self.addCleanup(self.temp.cleanup)
        self.root = Path(self.temp.name)
        self.data = self.root / 'data'
        (self.data / 'imagenes').mkdir(parents=True)
        (self.data / 'imagenes' / 'prueba.txt').write_text('imagen de ensayo')
        self.config = self.root / 'client.cnf'
        self.config.write_text('[client]\n')

    def make_backup(self):
        def fake_dump(command, **kwargs):
            sql = next(arg.split('=', 1)[1] for arg in command if arg.startswith('--result-file='))
            Path(sql).write_text('CREATE TABLE prueba(id INT);')
            return ''
        with patch.object(backup, 'run', side_effect=fake_dump):
            return backup.backup(self.config, 'ensayo', self.data, self.root / 'backups')

    def test_backup_and_restore_preserve_files_and_dry_run_does_not_write(self):
        source = self.make_backup()
        target = self.root / 'restored'
        with patch.object(backup, 'run', return_value='0') as mysql:
            backup.restore(source, self.config, 'restore_ensayo', target)
            self.assertFalse(target.exists())
            self.assertEqual(mysql.call_count, 1)
            backup.restore(source, self.config, 'restore_ensayo', target, apply=True)
        self.assertEqual((target / 'imagenes/prueba.txt').read_text(), 'imagen de ensayo')

    def test_occupied_database_is_rejected_before_restore(self):
        source = self.make_backup()
        target = self.root / 'restored'
        with patch.object(backup, 'run', return_value='2') as mysql:
            with self.assertRaises(ValueError):
                backup.restore(source, self.config, 'restore_ensayo', target, apply=True)
            self.assertEqual(mysql.call_count, 1)
        self.assertFalse(target.exists())

    def test_occupied_directory_is_rejected_without_calling_mysql(self):
        source = self.make_backup()
        with patch.object(backup, 'run') as mysql:
            with self.assertRaises(ValueError):
                backup.restore(source, self.config, 'restore_ensayo', self.data, apply=True)
            mysql.assert_not_called()

    def test_corruption_is_rejected(self):
        source = self.make_backup()
        (source / 'database.sql').write_text('alterado')
        with self.assertRaises(ValueError):
            backup.verify(source)

    def test_unlisted_files_are_rejected(self):
        source = self.make_backup()
        (source / 'extra.txt').write_text('extra')
        with self.assertRaises(ValueError):
            backup.verify(source)

    def test_traversal_is_rejected(self):
        source = self.make_backup()
        manifest = json.loads((source / 'manifest.json').read_text())
        manifest['files'][0]['path'] = '../client.cnf'
        (source / 'manifest.json').write_text(json.dumps(manifest))
        with self.assertRaises(ValueError):
            backup.verify(source)

    def test_backup_inside_data_is_rejected(self):
        with patch.object(backup, 'run') as mysql:
            with self.assertRaises(ValueError):
                backup.backup(self.config, 'ensayo', self.data, self.data / 'backups')
            mysql.assert_not_called()

    def test_env_values_are_literal_and_example_is_rejected(self):
        with self.assertRaises(ValueError):
            start.read_environment(PROJECT / 'prod.env.example')
        env = self.root / 'prod.env'
        env.write_text('\n'.join(['DB_URL=jdbc:mysql://127.0.0.1/ensayo', 'DB_USER=ensayo',
            'DB_PASSWORD="$(no-ejecutar);clave#literal"', 'APP_DATA_DIR=' + str(self.data),
            'APP_LOG_DIR=' + str(self.root / 'logs'), 'MAIL_HOST=smtp.example.invalid',
            'MAIL_USERNAME=ensayo', 'MAIL_PASSWORD=clave']))
        values = start.read_environment(env)
        self.assertEqual(values['DB_PASSWORD'], '$(no-ejecutar);clave#literal')
        with env.open('a') as stream:
            stream.write('\nSPRING_CONFIG_LOCATION=archivo-privado')
        with self.assertRaises(ValueError):
            start.read_environment(env)

if __name__ == '__main__':
    unittest.main()
