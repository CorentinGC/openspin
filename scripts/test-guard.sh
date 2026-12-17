#!/bin/sh
# Self-test of the guard: every planted leak must fail check-anonymity.sh and
# scrubbed values must pass. Leaks are assembled at run time so that this file
# stays clean itself.
set -eu
root=$(cd "$(dirname "$0")/.." && pwd)
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
fail=0

# run_case <pass|fail> <label> <content> [<.scrub-local literal>]
run_case() {
  rm -rf "$work/repo"
  mkdir -p "$work/repo/scripts"
  cp "$root/scripts/check-anonymity.sh" "$work/repo/scripts/"
  (cd "$work/repo" && git init -q && printf '%s\n' "$3" > sample.txt && git add .)
  [ $# -lt 4 ] || printf '%s\n' "$4" > "$work/repo/.scrub-local"
  if (cd "$work/repo" && sh scripts/check-anonymity.sh >/dev/null 2>&1); then got=pass; else got=fail; fi
  if [ "$got" = "$1" ]; then echo "ok   $2"; else echo "FAIL $2 (expected $1, got $got)"; fail=1; fi
}

at=@; ten=10; c=168; m=aa:bb:cc; u=Users; q='"'

run_case pass "scrubbed values" "ip 192.0.2.1 1.1.1.1 guest${at}example.com 00:00:00:00:00:00 ${q}serial${q}: ${q}<redacted>${q}"
run_case pass "public IP next to a private range" "version 1${ten}.1.2.3"
run_case pass "commit hash" "uses: actions/checkout@0123456789abcdef0123456789abcdef01234567"
run_case pass "version pair" "1.20.0, 2.5.0"
run_case fail "private IP" "gw 192.${c}.1.1"
run_case fail "e-mail" "contact bob${at}corp.fr"
run_case fail "MAC" "${m}:dd:ee:ff"
run_case fail "VIN" "vin VFA12345${at#@}6AB123456"
run_case fail "GPS" "48.${ten}12345, 2.${ten}54321"
run_case fail "GPS in JSON" "{${q}lat${q}:48.${ten}12345,${q}lon${q}:2.${ten}54321}"
run_case fail "USB serial" "{${q}serial${q}:${q}ABC${ten}99${q}}"
run_case fail "home path" "/${u}/someone/project"
run_case fail "local literal" "Hello HUNTER-SECRET-TOKEN" "hunter-secret-token"
exit $fail
