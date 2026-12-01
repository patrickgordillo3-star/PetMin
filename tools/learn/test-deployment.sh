#!/usr/bin/env bash
# Regression tests: no network, no real systemd/Nginx changes, no database access.
set -euo pipefail
root=$(cd -- "$(dirname -- "$0")/../.." && pwd)
mkdir -p "$root/build"
fixtures=$(mktemp -d "$root/build/learn-deployment-tests.XXXXXX")
source "$root/deploy/learn/deployment-checks.sh"
export LEARN_TEST_COUNTER="$fixtures/counter"
export LEARN_TEST_SCENARIO=reload
sleep() { :; }
curl() {
    local body=''
    local previous=''
    for argument in "$@"; do
        [[ $argument != -k && $argument != --insecure ]] || return 99
        if [[ $previous == -o ]]; then body=$argument; fi
        previous=$argument
    done
    [[ " $* " == *' --resolve petmin-iot.duckdns.org:443:127.0.0.1 '* ]] || return 98
    local count=0
    [[ ! -f $LEARN_TEST_COUNTER ]] || count=$(cat "$LEARN_TEST_COUNTER")
    count=$((count+1))
    printf '%s' "$count" > "$LEARN_TEST_COUNTER"
    if [[ $LEARN_TEST_SCENARIO == invalid-cert || ( $LEARN_TEST_SCENARIO == reload && $count -lt 3 ) ]]; then
        echo 'certificate does not match hostname' >&2
        printf '000'
        return 60
    fi
    if [[ $LEARN_TEST_SCENARIO == wrong-site ]]; then
        printf '<html>Another site</html>' > "$body"
    else
        printf '{"projectId":"petmin-eb99b"}' > "$body"
    fi
    printf '200'
}
wait_for_learn_https petmin-iot.duckdns.org 4
[[ $(cat "$LEARN_TEST_COUNTER") == 3 ]]
echo 'PASS: waits through the old certificate until the new vhost is ready'
printf '0' > "$LEARN_TEST_COUNTER"
export LEARN_TEST_SCENARIO=invalid-cert
if wait_for_learn_https petmin-iot.duckdns.org 3 >"$fixtures/cert-error" 2>&1; then
    echo 'FAIL: accepted an invalid certificate' >&2; exit 1
fi
[[ $(cat "$LEARN_TEST_COUNTER") == 3 ]]
echo 'PASS: rejects a persistent certificate mismatch'
printf '0' > "$LEARN_TEST_COUNTER"
export LEARN_TEST_SCENARIO=wrong-site
if wait_for_learn_https petmin-iot.duckdns.org 2 >"$fixtures/site-error" 2>&1; then
    echo 'FAIL: accepted a different website with HTTP 200' >&2; exit 1
fi
echo 'PASS: rejects an unrelated website even with HTTP 200'

printf 'original bank' > "$fixtures/source.db"
printf 'bank preserved on server' > "$fixtures/existing.db"
prepare_learn_database "$fixtures/source.db" "$fixtures/existing.db" --resume
[[ $(cat "$fixtures/existing.db") == 'bank preserved on server' ]]
if prepare_learn_database "$fixtures/source.db" "$fixtures/existing.db"; then
    echo 'FAIL: overwrote an existing bank without resume' >&2; exit 1
fi
[[ $(cat "$fixtures/existing.db") == 'bank preserved on server' ]]
echo 'PASS: resume preserves the existing bank; first install refuses to overwrite it'
prepare_learn_database "$fixtures/source.db" "$fixtures/new.db"
cmp -- "$fixtures/source.db" "$fixtures/new.db"
echo 'PASS: first installation copies the initial bank only to a new path'

# Extract the actual rollback implementation and mock only its system commands.
export LEARN_TEST_CLEANUP="$fixtures/cleanup"
{
    printf 'set -Eeuo pipefail\ninstaller_pid=$BASHPID\n'
    sed -n '/^rollback() {/,/^}/p' "$root/deploy/learn/install-server.sh"
    cat <<'HARNESS'
systemctl() { :; }
nginx() { return 0; }
rm() { printf 'cleanup\n' >> "$LEARN_TEST_CLEANUP"; }
trap 'rollback "$?"' ERR
value=$(false)
HARNESS
} > "$fixtures/rollback.sh"
code=0
bash "$fixtures/rollback.sh" >"$fixtures/rollback-output" 2>&1 || code=$?
[[ $code == 1 && $(wc -l < "$LEARN_TEST_CLEANUP") == 1 ]]
echo 'PASS: command-substitution failure cleans up only once in the main shell'
echo "6 deployment checks passed. Fixtures: $fixtures"
