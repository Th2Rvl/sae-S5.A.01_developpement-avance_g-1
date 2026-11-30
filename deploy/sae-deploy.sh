#!/usr/bin/env bash
# =============================================================================
# Seul point d'entrée du compte "deploy"
# =============================================================================
set -euo pipefail

SAE="/home/user/Documents/sae-s5"
ACTION="${1:-}"
CIBLE="${2:-}"

# API de production : le service du compose doit utiliser l'image publiée par la CI,
#   image: ghcr.io/th2rvl/tgv-workfloor:latest   (et non "build:")
COMPOSE=(docker compose --project-directory "$SAE")
SERVICE_API="api"                       # À VÉRIFIER : nom du service de l'API dans le compose de prod

# Récupère la dernière image de l'API publiée sur ghcr.io et redémarre son conteneur
mettre_a_jour_api() {
  echo ">>> Récupération de la dernière image de l'API"
  "${COMPOSE[@]}" pull "$SERVICE_API"
  echo ">>> Redémarrage de l'API"
  "${COMPOSE[@]}" up -d --no-deps "$SERVICE_API"   # --no-deps : ne touche pas à la base
  # Contrôle : le conteneur doit tourner, sinon le déploiement échoue dans la CI
  if [[ -z "$("${COMPOSE[@]}" ps --status running --quiet "$SERVICE_API")" ]]; then
    echo "L'API ne tourne pas après le redémarrage."
    "${COMPOSE[@]}" logs --tail 50 "$SERVICE_API"
    exit 1
  fi
  docker image prune -f > /dev/null      # supprime les anciennes versions devenues sans tag
  echo ">>> API à jour : $("${COMPOSE[@]}" images --quiet "$SERVICE_API")"
}

# Seul environnement : la production (le paramètre reste exigé, la CI appelle "migrer prod")
case "$CIBLE" in
  prod) ;;
  *) echo "Usage : sae-deploy <info|migrer> prod"; exit 1 ;;
esac

# Liste blanche des actions
case "$ACTION" in
  info)
    "$SAE/scripts/migrationBDD.sh" "$CIBLE" info
    ;;
  migrer)
    # La sauvegarde de prod est faite par migrationBDD.sh juste avant le migrate
    git -C "$SAE/depot-$CIBLE" pull --ff-only            # récupère les migrations de la branche
    "$SAE/scripts/migrationBDD.sh" "$CIBLE" migrate
    "$SAE/scripts/migrationBDD.sh" "$CIBLE" validate     # contrôle final
    mettre_a_jour_api                                    # image publiée par la CI après le merge dans main
    ;;
  *)
    echo "Action refusée : $ACTION"; exit 1
    ;;
esac
