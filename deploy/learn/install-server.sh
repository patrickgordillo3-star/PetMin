#!/usr/bin/env bash
# First deployment only. Credentials are entered locally and never passed as arguments.
set -Eeuo pipefail
[[ $EUID -eq 0 && ( $# -eq 2 || ( $# -eq 3 && $3 == --resume ) ) ]] || {
    echo "Uso: sudo bash $0 dominio IPv4 [--resume]" >&2; exit 1;
}
domain=$1
expected_ip=$2
resume=${3:-}
installer_pid=$BASHPID
[[ $domain =~ ^[a-zA-Z0-9]([a-zA-Z0-9.-]*[a-zA-Z0-9])?$ && $domain == *.* ]] || exit 1
[[ $expected_ip =~ ^[0-9]+\.[0-9]+\.[0-9]+\.[0-9]+$ ]] || exit 1
bundle=$(cd -- "$(dirname -- "$0")" && pwd)
for dependency in java openssl curl nginx systemctl htpasswd ss getent install sha256sum mktemp cmp; do
    command -v "$dependency" >/dev/null || { echo "Falta instalar: $dependency" >&2; exit 1; }
done
java_feature=$(java -version 2>&1 | sed -nE '1s/.*version "([0-9]+).*/\1/p')
[[ $java_feature =~ ^[0-9]+$ && $java_feature -ge 21 ]] || { echo 'Se requiere Java 21 o posterior.' >&2; exit 1; }
getent ahostsv4 "$domain" | awk '{print $1}' | sort -u | grep -Fx "$expected_ip" >/dev/null || {
    echo 'El DNS no corresponde al servidor nuevo.' >&2; exit 1;
}
for file in petmin-learn.jar SHA256SUMS firebase-web-api-key.txt petmin-learn.service nginx.conf.example renew-nginx.sh.example deployment-checks.sh; do
    [[ -f "$bundle/$file" ]] || { echo "Falta archivo del paquete: $file" >&2; exit 1; }
done
(cd "$bundle" && sha256sum -c SHA256SUMS)
source "$bundle/deployment-checks.sh"
[[ -r /etc/letsencrypt/live/$domain/fullchain.pem && -r /etc/letsencrypt/live/$domain/privkey.pem ]] || {
    echo 'Falta el certificado emitido previamente.' >&2; exit 1;
}
openssl verify -CAfile /etc/ssl/certs/ca-certificates.crt \
    -untrusted "/etc/letsencrypt/live/$domain/chain.pem" -verify_hostname "$domain" \
    "/etc/letsencrypt/live/$domain/cert.pem" >/dev/null
nginx -t
# Refuse to take over a hostname already used by another site.
if nginx -T 2>/dev/null | awk -v host="$domain" '
    /^[ \t]*server_name[ \t]/ { for(i=2;i<=NF;i++){ name=$i; gsub(/;/,"",name); if(name==host) found=1 } }
    END { exit !found }'; then
    echo 'Ese dominio ya está configurado en Nginx. Revisar antes de instalar.' >&2; exit 1
fi
if ss -lnt | awk '{print $4}' | grep -E '(^|:)8081$' >/dev/null; then
    echo 'El puerto local 8081 está ocupado; no se detuvo ningún otro servicio.' >&2; exit 1
fi
for target in /etc/systemd/system/petmin-learn.service /etc/petmin-learn/server.env \
    /opt/petmin-learn/petmin-learn.jar /etc/nginx/sites-available/petmin-learn \
    /etc/nginx/sites-enabled/petmin-learn \
    /etc/letsencrypt/renewal-hooks/deploy/petmin-learn-nginx; do
    [[ ! -e $target && ! -L $target ]] || { echo "Ya existe $target; no se sobrescribe una instalación o base anterior." >&2; exit 1; }
done
database=/var/lib/petmin-learn/petminlearn.mv.db
if [[ -n $resume ]]; then
    [[ -f $database && ! -L $database ]] || { echo 'No se encontró la base conservada para reanudar.' >&2; exit 1; }
elif [[ -e $database || -L $database ]]; then
    echo 'Ya existe una base. Para conservarla tras una instalación fallida, usa --resume.' >&2; exit 1
fi
firebase_key=$(cat "$bundle/firebase-web-api-key.txt")
[[ $firebase_key =~ ^[A-Za-z0-9_-]{20,200}$ ]] || { echo 'Configuración pública Firebase no válida.' >&2; exit 1; }
read -r -p 'Usuario para administrar Learn (3-40 letras, números, punto, guion): ' admin_user
[[ $admin_user =~ ^[A-Za-z0-9_.-]{3,40}$ ]] || exit 1
read -r -s -p 'Contraseña nueva para administrar Learn (mínimo 12 caracteres): ' admin_password; echo
read -r -s -p 'Repite la contraseña: ' admin_confirmation; echo
[[ ${#admin_password} -ge 12 && $admin_password == "$admin_confirmation" ]] || { echo 'Contraseñas distintas o demasiado cortas.' >&2; exit 1; }
admin_hash=$(printf '%s\n' "$admin_password" | htpasswd -niB -C 12 "$admin_user")
admin_hash=${admin_hash#*:}
unset admin_password admin_confirmation
if [[ -n $resume ]]; then
    backup="/var/backups/petmin-learn/$(date +%Y%m%d-%H%M%S)-$$"
    install -d -o root -g root -m 700 "$backup"
    install -o root -g root -m 600 "$database" "$backup/petminlearn.mv.db"
    cmp -- "$database" "$backup/petminlearn.mv.db"
    echo "Se conservará la base existente. Respaldo previo: $backup"
fi
rollback() {
    local code=${1:-1}
    # ERR is inherited in command substitutions. Only the main shell may clean up.
    [[ $BASHPID -eq $installer_pid ]] || exit "$code"
    trap - ERR INT TERM
    set +e
    systemctl disable --now petmin-learn.service >/dev/null 2>&1 || true
    # Only files created by this first-install script are removed. Keep database data.
    rm -f /etc/nginx/sites-enabled/petmin-learn /etc/nginx/sites-available/petmin-learn \
        /etc/systemd/system/petmin-learn.service /opt/petmin-learn/petmin-learn.jar \
        /etc/petmin-learn/server.env /etc/letsencrypt/renewal-hooks/deploy/petmin-learn-nginx
    systemctl daemon-reload
    nginx -t && systemctl reload nginx || true
    echo 'La instalación falló. Se retiró solo la configuración nueva. Los datos de /var/lib/petmin-learn se conservaron; revisar antes de reintentar.' >&2
    exit "${code:-1}"
}
trap 'rollback "$?"' ERR
trap 'rollback 130' INT
trap 'rollback 143' TERM
id petmin-learn >/dev/null 2>&1 || useradd --system --home-dir /var/lib/petmin-learn --shell /usr/sbin/nologin petmin-learn
install -d -o petmin-learn -g petmin-learn -m 700 /var/lib/petmin-learn
install -d -o root -g root -m 755 /opt/petmin-learn /var/www/petmin-learn-acme
install -d -o root -g root -m 700 /etc/petmin-learn
prepare_learn_database "$bundle/initial-database.mv.db" "$database" "$resume"
if [[ -f $database ]]; then
    chown petmin-learn:petmin-learn "$database"
    chmod 600 "$database"
fi
umask 077
printf 'PETMIN_ADMIN_USERNAME=%s\nPETMIN_ADMIN_PASSWORD_HASH=%s\nPETMIN_FIREBASE_API_KEY=%s\nPETMIN_STORE_DEMO_ENABLED=true\n' \
    "$admin_user" "$admin_hash" "$firebase_key" > /etc/petmin-learn/server.env
unset admin_hash firebase_key
install -o root -g root -m 644 "$bundle/petmin-learn.jar" /opt/petmin-learn/petmin-learn.jar
install -o root -g root -m 644 "$bundle/petmin-learn.service" /etc/systemd/system/petmin-learn.service
systemctl daemon-reload
systemctl enable --now petmin-learn.service
ready=false
for attempt in $(seq 1 45); do
    status=$(curl --noproxy '*' -s --max-time 2 -o /dev/null -w '%{http_code}' http://127.0.0.1:8081/api/v1/public/config || true)
    if [[ $status == 200 ]]; then ready=true; break; fi
    sleep 1
done
$ready || { echo 'Learn no inició a tiempo. Revisar journalctl -u petmin-learn.' >&2; false; }
for route in /paquetes /api/v1/mobile/quiz; do
    status=$(curl --noproxy '*' -sS --max-time 5 -o /dev/null -w '%{http_code}' "http://127.0.0.1:8081$route" || true)
    [[ $status == 401 ]] || { echo "La protección de $route no respondió 401; no se publica." >&2; false; }
done
sed "s/@HOST@/$domain/g" "$bundle/nginx.conf.example" > /etc/nginx/sites-available/petmin-learn
chmod 644 /etc/nginx/sites-available/petmin-learn
ln -s /etc/nginx/sites-available/petmin-learn /etc/nginx/sites-enabled/petmin-learn
nginx -t
systemctl reload nginx
if ! wait_for_learn_https "$domain"; then
    echo 'Certificado que presenta actualmente Nginx en loopback:' >&2
    openssl s_client -connect 127.0.0.1:443 -servername "$domain" </dev/null 2>/dev/null | \
        openssl x509 -noout -subject -ext subjectAltName >&2 || true
    rollback 1
fi
install -d -o root -g root -m 755 /etc/letsencrypt/renewal-hooks/deploy
sed "s/@HOST@/$domain/g" "$bundle/renew-nginx.sh.example" > /etc/letsencrypt/renewal-hooks/deploy/petmin-learn-nginx
chmod 750 /etc/letsencrypt/renewal-hooks/deploy/petmin-learn-nginx
trap - ERR INT TERM
echo "PetMin Learn inició: https://$domain/tienda"
echo "Administración protegida: https://$domain/paquetes"
echo 'Las compras siguen siendo simuladas. No se modificaron Node-RED, MQTT ni el firewall.'
echo 'Falta verificar acceso externo y la app por Wi-Fi/datos móviles.'
