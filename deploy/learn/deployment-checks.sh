#!/usr/bin/env bash
# Sourced by the installer. A reload signal is not proof that the new TLS vhost is ready.
prepare_learn_database() {
    local source=$1
    local target=$2
    local resume=${3:-}
    if [[ $resume == --resume ]]; then
        [[ -f $target && ! -L $target ]] || return 1
        return 0
    fi
    [[ ! -e $target && ! -L $target ]] || return 1
    if [[ -f $source ]]; then install -m 600 "$source" "$target"; fi
    return 0
}

wait_for_learn_https() {
    local domain=$1
    local attempts=${2:-20}
    local status
    local error_file
    local body_file
    local check
    error_file=$(mktemp)
    body_file=$(mktemp)
    for ((check=1; check<=attempts; check++)); do
        if status=$(curl --noproxy '*' -sS --max-time 3 \
            --resolve "$domain:443:127.0.0.1" -o "$body_file" -w '%{http_code}' \
            "https://$domain/api/v1/public/config" 2>"$error_file"); then
            if [[ $status == 200 ]] && grep -Eq '"projectId"[[:space:]]*:[[:space:]]*"petmin-eb99b"' "$body_file"; then
                rm -f -- "$error_file" "$body_file"
                return 0
            fi
        fi
        if ((check < attempts)); then sleep 1; fi
    done
    echo "HTTPS no quedó listo para $domain (último estado: ${status:-sin respuesta})." >&2
    echo 'No se validó el certificado y la configuración pública de PetMin Learn.' >&2
    cat "$error_file" >&2
    rm -f -- "$error_file" "$body_file"
    return 1
}
