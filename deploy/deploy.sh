#!/usr/bin/env bash
# Deploie un environnement : met le clone a jour, reconstruit l'image et relance l'application.
#
#   deploy.sh staging [<sha>]
#   deploy.sh production [<sha>]
#
# Appele par la CI via une cle SSH limitee a ce script (authorized_keys : command="..."), qui
# recoit alors ses arguments dans SSH_ORIGINAL_COMMAND. Sans sha, deploie la tete de la branche ;
# avec, deploie ce commit, qui doit appartenir a la branche (celui que la CI vient de tester).
#
# BIKETEAM_HOME (defaut /home/biketeam) contient un dossier par environnement.
set -euo pipefail

usage() { sed -n '2,10p' "$0" >&2; exit 2; }

# tout est dans main, lu en entier avant d'etre execute : git reset peut reecrire ce fichier
main() {
  if [[ -n "${SSH_ORIGINAL_COMMAND:-}" ]]; then
    read -r -a args <<<"$SSH_ORIGINAL_COMMAND"
  else
    args=("$@")
  fi
  ((${#args[@]} >= 1 && ${#args[@]} <= 2)) || usage

  env="${args[0]}"
  sha="${args[1]:-}"
  case "$env" in
    production) branch=master ;;
    staging) branch=develop ;;
    *) usage ;;
  esac
  [[ -z "$sha" || "$sha" =~ ^[0-9a-f]{7,40}$ ]] || usage

  home="${BIKETEAM_HOME:-/home/biketeam}"
  base="$home/$env"
  src="$base/src"

  # un seul deploiement a la fois par environnement
  exec 9>"$base/deploy.lock"
  flock -n 9 || { echo "Un deploiement de $env est deja en cours." >&2; exit 1; }

  git -C "$src" fetch -q origin "$branch"
  target="origin/$branch"
  if [[ -n "$sha" ]]; then
    git -C "$src" merge-base --is-ancestor "$sha" "origin/$branch" ||
      { echo "$sha n'appartient pas a $branch." >&2; exit 1; }
    target="$sha"
  fi
  git -C "$src" reset -q --hard "$target"
  echo "$env : $(git -C "$src" log --oneline -1)"

  compose="$src/deploy/compose.sh"
  "$compose" "$env" build --pull app
  "$compose" "$env" up -d --remove-orphans
  "$compose" "$env" ps
  # images precedentes de biketeam seulement : le serveur est partage
  docker image prune -f --filter label=info.tomacla.biketeam.image=app >/dev/null
}

main "$@"
exit
