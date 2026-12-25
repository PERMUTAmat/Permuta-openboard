#!/bin/sh
set -eu
cd -- "$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)"
if ! command -v python3 >/dev/null 2>&1; then
  printf '%s\n' 'Instale Python 3.9 ou superior pelo gerenciador de aplicativos da sua distribuição.' >&2
  exit 1
fi
exec python3 ./permuta.py "$@"
