#!/usr/bin/env bash
# =============================================================================
# Logique de déploiement, versionnée dans le dépôt.
# Lancé par /usr/local/bin/sae-deploy (voir lanceur-sae-deploy.sh), qui a déjà
# vérifié les arguments et fait le "git pull" : c'est donc toujours la version
# de main qui s'exécute.
# Usage : sae-deploy.sh <info|migrer> prod
# =============================================================================
set -euo pipefail

ICI="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"   # .../sae-s5/depot-prod/deploy
SAE="$(cd "$ICI/../.." && pwd)"                        # .../sae-s5 (docker-compose.yml, .env)
ACTION="${1:-}"
CIBLE="${2:-}"

# Via sudo, le dossier courant reste celui du compte "deploy" (/home/deploy), illisible
cd "$SAE"

# API de production : le service "api" du compose utilise l'image publiée par la CI
#   image: ghcr.io/th2rvl/tgv-workfloor:latest
COMPOSE=(docker compose --project-directory "$SAE")
SERVICE_API="api"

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
    "$ICI/migrationBDD.sh" "$CIBLE" info
    ;;
  migrer)
    # Le git pull a déjà été fait par le lanceur ; la sauvegarde de prod est faite
    # par migrationBDD.sh juste avant le migrate
    "$ICI/migrationBDD.sh" "$CIBLE" migrate
    "$ICI/migrationBDD.sh" "$CIBLE" validate     # contrôle final
    mettre_a_jour_api                            # image publiée par la CI après le merge dans main
    ;;
  *)
    echo "Action refusée : $ACTION"; exit 1
    ;;
esac