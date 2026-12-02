#!/usr/bin/env bash
# =============================================================================
# Lanceur FIXE, installé (par root) dans /usr/local/bin/sae-deploy :
#   sudo install -o root -g root -m 0755 deploy/lanceur-sae-deploy.sh /usr/local/bin/sae-deploy
#
# Seul point d'entrée du compte "deploy" (règle sudo, s'exécute en "user").
# Il vérifie les arguments, met le clone à jour, puis passe la main au script
# versionné deploy/sae-deploy.sh. Le pull est fait ICI, avant le lancement :
# un script bash ne doit pas être réécrit pendant qu'il s'exécute.
# Ce fichier change rarement : le modifier impose de le réinstaller à la main.
# Usage : sae-deploy <info|migrer> prod
# =============================================================================
set -euo pipefail

DEPOT="/home/user/Documents/sae-s5/depot-prod"
BRANCHE="main"
ACTION="${1:-}"
CIBLE="${2:-}"

# Listes blanches (le script du dépôt les revérifie)
case "$CIBLE" in
  prod) ;;
  *) echo "Usage : sae-deploy <info|migrer> prod"; exit 1 ;;
esac
case "$ACTION" in
  info|migrer) ;;
  *) echo "Action refusée : $ACTION"; exit 1 ;;
esac

if [[ "$ACTION" == "migrer" ]]; then
  # On ne déploie que main : refuse si le clone a été basculé sur une autre branche
  actuelle="$(git -C "$DEPOT" rev-parse --abbrev-ref HEAD)"
  [[ "$actuelle" == "$BRANCHE" ]] || { echo "Le clone est sur '$actuelle', pas sur '$BRANCHE'."; exit 1; }
  git -C "$DEPOT" pull --ff-only origin "$BRANCHE"   # récupère scripts et migrations de main
fi

# "bash" explicite : ne dépend pas du bit exécutable du fichier dans le clone
exec bash "$DEPOT/deploy/sae-deploy.sh" "$ACTION" "$CIBLE"
