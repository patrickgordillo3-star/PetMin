#!/usr/bin/env bash
set -Eeuo pipefail
[[ $EUID -eq 0 && $# -eq 1 ]] || { echo "Uso: sudo bash $0 dominio" >&2; exit 1; }
domain=$1
[[ $domain =~ ^[a-zA-Z0-9]([a-zA-Z0-9.-]*[a-zA-Z0-9])?$ && $domain == *.* ]] || exit 1
bundle=$(cd -- "$(dirname -- "$0")" && pwd)
owner_pid=$BASHPID
for name in petmin-learn.jar SHA256SUMS deployment-checks.sh verify-complete-catalog.py; do [[ -f "$bundle/$name" ]] || exit 1; done
(cd "$bundle" && sha256sum -c SHA256SUMS)
source "$bundle/deployment-checks.sh"
command -v python3 >/dev/null
for file in /opt/petmin-learn/petmin-learn.jar /etc/systemd/system/petmin-learn.service /etc/petmin-learn/server.env /var/lib/petmin-learn/petminlearn.mv.db; do
    [[ -f $file && ! -L $file ]] || { echo "Falta instalación existente: $file" >&2; exit 1; }
done
systemctl is-active --quiet petmin-learn.service
wait_for_learn_https "$domain" 3
backup="/var/backups/petmin-learn/complete-$(date +%Y%m%d-%H%M%S)-$$"
install -d -o root -g root -m 700 "$backup"
install -o root -g root -m 600 /opt/petmin-learn/petmin-learn.jar "$backup/previous.jar"
dropin=/etc/systemd/system/petmin-learn.service.d/30-complete-catalog.conf
[[ ! -L /etc/systemd/system/petmin-learn.service.d && ! -L $dropin ]] || exit 1
had_dropin=false
if [[ -f $dropin ]]; then install -o root -g root -m 600 "$dropin" "$backup/previous-dropin.conf"; had_dropin=true; fi
rollback() {
    local code=${1:-1}
    [[ $BASHPID -eq $owner_pid ]] || exit "$code"
    trap - ERR INT TERM
    set +e
    systemctl stop petmin-learn.service
    install -o root -g root -m 644 "$backup/previous.jar" /opt/petmin-learn/petmin-learn.jar
    if $had_dropin; then install -o root -g root -m 644 "$backup/previous-dropin.conf" "$dropin"; else rm -f -- "$dropin"; fi
    systemctl daemon-reload
    systemctl start petmin-learn.service
    echo "No se completó la actualización. Se repuso el JAR y la configuración anteriores. Respaldo: $backup" >&2
    echo 'La base no se reemplazó ni se restauró automáticamente; conserva cualquier transacción nueva.' >&2
    exit "$code"
}
trap 'rollback "$?"' ERR
trap 'rollback 130' INT
trap 'rollback 143' TERM
echo 'Respaldando la base cerrada y actualizando Learn. No desconectes esta sesión.'
systemctl stop petmin-learn.service
install -o root -g root -m 600 /var/lib/petmin-learn/petminlearn.mv.db "$backup/petminlearn.mv.db"
cmp -- /var/lib/petmin-learn/petminlearn.mv.db "$backup/petminlearn.mv.db"
install -d -o root -g root -m 755 /etc/systemd/system/petmin-learn.service.d
printf '[Service]\nEnvironment=PETMIN_CATALOG_IMPORT_ENABLED=true\n' > "$dropin"
chmod 644 "$dropin"
install -o root -g root -m 644 "$bundle/petmin-learn.jar" /opt/petmin-learn/petmin-learn.jar
systemctl daemon-reload
systemctl start petmin-learn.service
ready=false
deadline=$((SECONDS + 180))
while (( SECONDS < deadline )); do
    if curl --noproxy '*' -fsS --max-time 3 http://127.0.0.1:8081/api/v1/public/catalog 2>/dev/null | python3 "$bundle/verify-complete-catalog.py"; then ready=true; break; fi
    sleep 1
done
$ready || { echo 'El catálogo no quedó completo. Consulta journalctl -u petmin-learn -n 80.' >&2; rollback 1; }
for path in /paquetes /api/v1/mobile/library /api/v1/mobile/progress; do
    status=$(curl --noproxy '*' -s --max-time 5 -o /dev/null -w '%{http_code}' "http://127.0.0.1:8081$path" || true)
    [[ $status == 401 ]] || { echo "Protección incorrecta en $path" >&2; rollback 1; }
done
curl --noproxy '*' -fsS --max-time 10 http://127.0.0.1:8081/tienda | grep -F 'Mi biblioteca' >/dev/null
wait_for_learn_https "$domain"
curl --noproxy '*' -fsS --max-time 15 "https://$domain/api/v1/public/catalog" | python3 "$bundle/verify-complete-catalog.py"
trap - ERR INT TERM
echo "Panel de usuario actualizado: https://$domain/tienda"
echo "Administración: https://$domain/contenido"
echo "Respaldo protegido: $backup"
echo 'Once temas completos; cuatro alternativas y una respuesta correcta por pregunta. Las activaciones siguen siendo simuladas.'
