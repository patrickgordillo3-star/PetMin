#!/usr/bin/env bash
# Run manually on the NEW Debian host. Never accepts passwords as arguments.
set -Eeuo pipefail
[[ $EUID -eq 0 ]] || { echo 'Ejecuta con sudo.' >&2; exit 1; }
[[ $# -eq 2 ]] || { echo "Uso: sudo bash $0 dominio IPv4-nueva" >&2; exit 1; }
domain=$1
expected_ip=$2
[[ $domain =~ ^[a-zA-Z0-9]([a-zA-Z0-9.-]*[a-zA-Z0-9])?$ && $domain == *.* ]] || exit 1
[[ $expected_ip =~ ^[0-9]+\.[0-9]+\.[0-9]+\.[0-9]+$ ]] || exit 1
bundle=$(cd -- "$(dirname -- "$0")" && pwd)
for command in getent openssl mosquitto_passwd systemctl install ss awk grep; do
    command -v "$command" >/dev/null || { echo "Falta instalar: $command" >&2; exit 1; }
done
getent ahostsv4 "$domain" | awk '{print $1}' | sort -u | grep -Fx "$expected_ip" >/dev/null || {
    echo 'El DNS todavía no apunta al servidor nuevo. No se cambió Mosquitto.' >&2; exit 1;
}
lineage="/etc/letsencrypt/live/$domain"
for file in cert.pem chain.pem fullchain.pem privkey.pem; do
    [[ -r "$lineage/$file" ]] || { echo "Falta certificado local: $lineage/$file" >&2; exit 1; }
done
[[ -f "$bundle/new-server.conf.example" && -f "$bundle/acl.example" && -f "$bundle/renew-petmin.sh.example" ]] || exit 1
[[ -f /etc/mosquitto/conf.d/esp32.conf && -f /etc/mosquitto/passwd ]] || {
    echo 'La instalación no coincide con la configuración revisada. No se modificó.' >&2; exit 1;
}
# Refuse to silently merge another listener or global authentication configuration.
if grep -RE --include='*.conf' --exclude='esp32.conf' \
    '^[[:space:]]*(listener|password_file|acl_file|per_listener_settings)[[:space:]]' \
    /etc/mosquitto/mosquitto.conf /etc/mosquitto/conf.d/ >/dev/null; then
    echo 'Hay otra configuración de listeners/autenticación; revisarla antes de migrar.' >&2; exit 1
fi
openssl x509 -in "$lineage/cert.pem" -noout -checkhost "$domain" >/dev/null
openssl verify -CAfile /etc/ssl/certs/ca-certificates.crt -untrusted "$lineage/chain.pem" \
    -verify_hostname "$domain" -show_chain "$lineage/cert.pem" | grep -F 'ISRG Root X1' >/dev/null || {
    echo 'El certificado no encadena a ISRG Root X1, requerido por el ESP32 actual.' >&2; exit 1;
}
cert_key=$(openssl x509 -in "$lineage/cert.pem" -pubkey -noout | openssl pkey -pubin -outform DER | sha256sum)
private_key=$(openssl pkey -in "$lineage/privkey.pem" -pubout -outform DER | sha256sum)
[[ $cert_key == "$private_key" ]] || { echo 'La clave y el certificado no coinciden.' >&2; exit 1; }
backup="/var/backups/petmin-mqtt/$(date +%Y%m%d-%H%M%S)-$$"
install -d -m 700 "$backup"
cp -p /etc/mosquitto/conf.d/esp32.conf "$backup/esp32.conf"
cp -p /etc/mosquitto/passwd "$backup/passwd"
for file in /etc/mosquitto/petmin/acl /etc/mosquitto/petmin/certs/fullchain.pem /etc/mosquitto/petmin/certs/privkey.pem; do
    [[ ! -f $file ]] || cp -p "$file" "$backup/$(basename "$file")"
done
changed=false
rollback() {
    local code=${1:-$?}
    trap - ERR INT TERM
    if $changed; then
        cp -p "$backup/esp32.conf" /etc/mosquitto/conf.d/esp32.conf
        cp -p "$backup/passwd" /etc/mosquitto/passwd
        for file in /etc/mosquitto/petmin/acl /etc/mosquitto/petmin/certs/fullchain.pem /etc/mosquitto/petmin/certs/privkey.pem; do
            if [[ -f "$backup/$(basename "$file")" ]]; then
                cp -p "$backup/$(basename "$file")" "$file"
            else
                rm -f -- "$file"
            fi
        done
        systemctl restart mosquitto || true
        echo "Migración fallida. Se restauró la configuración anterior. Copia local: $backup" >&2
    fi
    exit "$code"
}
trap rollback ERR
trap 'rollback 130' INT
trap 'rollback 143' TERM
changed=true
echo 'Define una contraseña NUEVA para Android (petmin-app-test-001). No se mostrará.'
mosquitto_passwd /etc/mosquitto/passwd petmin-app-test-001
echo 'Define otra contraseña NUEVA para ESP32 (petmin-device-001). No se mostrará.'
mosquitto_passwd /etc/mosquitto/passwd petmin-device-001
chown root:mosquitto /etc/mosquitto/passwd
chmod 640 /etc/mosquitto/passwd
install -d -o root -g mosquitto -m 750 /etc/mosquitto/petmin /etc/mosquitto/petmin/certs
install -o root -g mosquitto -m 640 "$bundle/acl.example" /etc/mosquitto/petmin/acl
install -o root -g mosquitto -m 640 "$lineage/fullchain.pem" /etc/mosquitto/petmin/certs/fullchain.pem
install -o root -g mosquitto -m 640 "$lineage/privkey.pem" /etc/mosquitto/petmin/certs/privkey.pem
install -o root -g mosquitto -m 640 "$bundle/new-server.conf.example" /etc/mosquitto/conf.d/esp32.conf
systemctl restart mosquitto
systemctl is-active --quiet mosquitto
openssl s_client -connect 127.0.0.1:8883 -servername "$domain" -verify_hostname "$domain" \
    -verify_return_error -CAfile /etc/ssl/certs/ca-certificates.crt </dev/null >/dev/null 2>&1
if ss -lnt | awk '{print $4}' | grep -E '(^|:)1883$' >/dev/null; then
    echo 'Todavía existe un listener 1883. Se cancela la migración.' >&2; false
fi
trap - ERR INT TERM
install -d -o root -g root -m 755 /etc/letsencrypt/renewal-hooks/deploy
sed "s/@DOMAIN@/$domain/g" "$bundle/renew-petmin.sh.example" > /etc/letsencrypt/renewal-hooks/deploy/petmin-mqtt
chown root:root /etc/letsencrypt/renewal-hooks/deploy/petmin-mqtt
chmod 750 /etc/letsencrypt/renewal-hooks/deploy/petmin-mqtt
echo "Listener TLS 8883 y certificado comprobados en el servidor. Respaldo: $backup"
echo 'Hook de renovación instalado. Comprueba el temporizador Certbot y su prueba de renovación.'
echo 'Falta comprobar acceso externo y actualizar las contraseñas de los clientes.'
echo 'No se enviaron comandos al servo ni se comprobó alimento dispensado.'
