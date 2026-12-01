#!/usr/bin/env bash
# Update the existing service JAR only. Never imports a database or changes credentials.
set -Eeuo pipefail
[[ $EUID -eq 0 && $# -eq 1 ]] || { echo "Uso: sudo bash $0 dominio" >&2; exit 1; }
domain=$1
[[ $domain =~ ^[a-zA-Z0-9]([a-zA-Z0-9.-]*[a-zA-Z0-9])?$ && $domain == *.* ]] || exit 1
bundle=$(cd -- "$(dirname -- "$0")" && pwd)
installer_pid=$BASHPID
for file in petmin-learn.jar SHA256SUMS deployment-checks.sh; do [[ -f "$bundle/$file" ]] || exit 1; done
(cd "$bundle" && sha256sum -c SHA256SUMS)
source "$bundle/deployment-checks.sh"
for file in /opt/petmin-learn/petmin-learn.jar /etc/systemd/system/petmin-learn.service \
    /etc/petmin-learn/server.env /var/lib/petmin-learn/petminlearn.mv.db; do
    [[ -f $file && ! -L $file ]] || { echo "Falta instalación existente: $file" >&2; exit 1; }
done
systemctl is-active --quiet petmin-learn.service
wait_for_learn_https "$domain" 3
backup="/var/backups/petmin-learn/update-$(date +%Y%m%d-%H%M%S)-$$"
install -d -o root -g root -m 700 "$backup"
install -o root -g root -m 600 /opt/petmin-learn/petmin-learn.jar "$backup/previous.jar"
rollback() {
    local code=${1:-1}
    [[ $BASHPID -eq $installer_pid ]] || exit "$code"
    trap - ERR INT TERM
    set +e
    systemctl stop petmin-learn.service
    install -o root -g root -m 644 "$backup/previous.jar" /opt/petmin-learn/petmin-learn.jar
    systemctl start petmin-learn.service
    echo "Actualización fallida: se repuso el JAR anterior. Comprueba el servicio. Respaldo: $backup" >&2
    echo 'No se restauró ni reemplazó automáticamente la base de datos.' >&2
    exit "$code"
}
trap 'rollback "$?"' ERR
trap 'rollback 130' INT
trap 'rollback 143' TERM
echo 'Se detendrá Learn unos segundos para respaldar su base cerrada y actualizar las vistas.'
systemctl stop petmin-learn.service
install -o root -g root -m 600 /var/lib/petmin-learn/petminlearn.mv.db "$backup/petminlearn.mv.db"
cmp -- /var/lib/petmin-learn/petminlearn.mv.db "$backup/petminlearn.mv.db"
install -o root -g root -m 644 "$bundle/petmin-learn.jar" /opt/petmin-learn/petmin-learn.jar
systemctl start petmin-learn.service
ready=false
for attempt in $(seq 1 45); do
    status=$(curl --noproxy '*' -s --max-time 2 -o /dev/null -w '%{http_code}' http://127.0.0.1:8081/api/v1/public/config || true)
    if [[ $status == 200 ]]; then ready=true; break; fi
    sleep 1
done
$ready || { echo 'Learn no quedó listo después de actualizar.' >&2; rollback 1; }
status=$(curl --noproxy '*' -s --max-time 5 -o /dev/null -w '%{http_code}' http://127.0.0.1:8081/paquetes || true)
[[ $status == 401 ]] || { echo 'La administración no quedó protegida.' >&2; rollback 1; }
curl --noproxy '*' -fsS --max-time 5 http://127.0.0.1:8081/css/workspace.css | grep -F 'workspace-sidebar' >/dev/null
if ! wait_for_learn_https "$domain"; then rollback 1; fi
trap - ERR INT TERM
echo "Panel actualizado: https://$domain/"
echo "Respaldo protegido: $backup"
echo 'La base, las credenciales, Nginx, Node-RED y MQTT no se reemplazaron.'
