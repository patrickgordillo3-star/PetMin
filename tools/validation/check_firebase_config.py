"""Validate the intentionally versioned Firebase Android client configuration.

Firebase documents these client identifiers as non-secret:
https://firebase.google.com/docs/android/setup
This validator never prints API keys or full configuration contents.
"""
import json
from pathlib import Path
import sys


def validate(path: Path) -> None:
    data = json.loads(path.read_text(encoding='utf-8-sig'))
    if not isinstance(data, dict) or not set(data).issubset({'project_info', 'client', 'configuration_version'}):
        raise ValueError('El archivo no es una configuracion Android de Firebase valida.')

    def reject_admin_fields(value):
        if isinstance(value, dict):
            forbidden = {'private_key', 'private_key_id', 'client_secret', 'password', 'refresh_token', 'access_token'}
            if set(value) & forbidden:
                raise ValueError('Se detectaron campos privados o administrativos; no versionar este archivo.')
            for child in value.values():
                reject_admin_fields(child)
        elif isinstance(value, list):
            for child in value:
                reject_admin_fields(child)

    reject_admin_fields(data)
    if data.get('project_info', {}).get('project_id') != 'petmin-eb99b':
        raise ValueError('El proyecto Firebase no corresponde a PetMin.')
    clients = [client for client in data.get('client', [])
               if client.get('client_info', {}).get('android_client_info', {}).get('package_name') == 'com.tecsup.petmin']
    if len(clients) != 1 or not clients[0].get('client_info', {}).get('mobilesdk_app_id'):
        raise ValueError('Falta el cliente Android com.tecsup.petmin o esta duplicado.')
    if not any(key.get('current_key') for key in clients[0].get('api_key', [])):
        raise ValueError('Falta el identificador API del cliente Android.')


if __name__ == '__main__':
    config = Path(sys.argv[1]) if len(sys.argv) > 1 else Path(__file__).resolve().parents[2] / 'app/google-services.json'
    try:
        validate(config)
    except (OSError, ValueError, TypeError, AttributeError):
        print('Configuracion Firebase invalida: comprueba el archivo Android, proyecto, paquete y campos privados.', file=sys.stderr)
        raise SystemExit(1)
    print('Firebase Android validado: petmin-eb99b / com.tecsup.petmin; sin campos administrativos.')
