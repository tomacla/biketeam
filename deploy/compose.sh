#!/usr/bin/env bash
# docker compose pour un environnement, avec les bons fichiers.
#
#   compose.sh production ps
#   compose.sh staging logs -f app
#   compose.sh production restart app
#   compose.sh production exec postgres psql -U biketeam biketeam_production
#
# BIKETEAM_HOME (defaut /home/biketeam) contient un dossier par environnement.
set -euo pipefail

usage() { sed -n '2,9p' "$0" >&2; exit 2; }

(($# >= 1)) || usage
env="$1"
shift
case "$env" in
  production | staging) ;;
  *) usage ;;
esac

base="${BIKETEAM_HOME:-/home/biketeam}/$env"
for f in "$base/src/deploy/compose.yml" "$base/.env" "$base/compose.env"; do
  [[ -f "$f" ]] || { echo "Fichier manquant : $f" >&2; exit 1; }
done

exec docker compose \
  --project-name "biketeam-$env" \
  --project-directory "$base" \
  --file "$base/src/deploy/compose.yml" \
  --env-file "$base/.env" \
  --env-file "$base/compose.env" \
  "$@"
