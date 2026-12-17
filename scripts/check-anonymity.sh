#!/bin/sh
# Fails when a file in the git index holds personal data.
# Run by .githooks/pre-commit and by CI. Reads the index (--cached), which is
# exactly what is about to be committed.
# Patterns are written so that they never match themselves.
set -u
cd "$(git rev-parse --show-toplevel)" || exit 2
status=0

# check <label> <forbidden ERE> <sed ERE of tolerated lines>
# git grep -o prints "file:line:match", so tolerated patterns anchor on the line end.
check() {
  hits=$(git grep --cached -I -n -o -E -e "$2" -- . 2>/dev/null | sed -E "/$3/d")
  if [ -n "$hits" ]; then
    printf '✗ %s:\n%s\n' "$1" "$hits" >&2
    status=1
  fi
}

check "private IPv4 address" \
  '(^|[^0-9.])(10\.[0-9]{1,3}|172\.(1[6-9]|2[0-9]|3[01])|192\.168)\.[0-9]{1,3}\.[0-9]{1,3}($|[^0-9])' '^$'
check "e-mail address" '[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}' \
  '@(example\.(com|org|net)|users\.noreply\.github\.com|anthropic\.com)$'
check "MAC or Bluetooth address" '[0-9A-Fa-f]{2}(:[0-9A-Fa-f]{2}){5}' ':00(:00){5}$'
check "vehicle identification number" \
  '(^|[^A-Za-z0-9])[A-HJ-NPR-Z0-9]{8}[0-9X][A-HJ-NPR-Z0-9]{2}[0-9]{6}($|[^A-Za-z0-9])' '[^0-9]?0{17}[^0-9]?$'
check "GPS coordinates" '-?[0-9]{1,2}\.[0-9]{5,}["]?[ ,;]+[^0-9-]{0,12}-?[0-9]{1,3}\.[0-9]{5,}' '^$'
check "USB serial number" '"serial" *: *"[^"]+"' '"(<redacted>|\[redacted\])"$'
check "home directory path" '/(Users|home)/[A-Za-z0-9_-]+' '\/home\/runner$'

# Private literals (name, plate, phone model…), one per line, never committed.
if [ -f .scrub-local ]; then
  pat=$(mktemp)
  sed '/^[[:space:]]*$/d' .scrub-local > "$pat"
  if [ -s "$pat" ]; then
    hits=$(git grep --cached -I -n -i -F -f "$pat" -- . 2>/dev/null)
    if [ -n "$hits" ]; then
      printf '✗ literal from .scrub-local:\n%s\n' "$hits" >&2
      status=1
    fi
  fi
  rm -f "$pat"
fi

[ $status -eq 0 ] && echo "✓ anonymity: no personal data in the index"
exit $status
