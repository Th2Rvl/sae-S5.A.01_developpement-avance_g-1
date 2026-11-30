#!/usr/bin/env bash
# =============================================================================
# Applique une commande Flyway sur la base de production.
# Usage : migrationBDD.sh prod <info|migrate|validate>
# =============================================================================
set -euo pipefail                       # arrêt immédiat à la moindre erreur

ENV_CIBLE="${1:-}"
COMMANDE="${2:-info}"

# Chemins déduits de l'emplacement du script (deploy/ dans le clone depot-prod),
# pour ne pas dépendre de $HOME ni du dossier depuis lequel on l'appelle
ICI="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
DEPOT="$(dirname "$ICI")"               # .../sae-s5/depot-prod
DOSSIER="$(dirname "$DEPOT")"           # .../sae-s5 (contient .env et docker-compose.yml)
FLYWAY_IMAGE="flyway/flyway:12.4.0"     # même version qu'en CI (bdd.yml)
RESEAU="sae-s5_default"                 # réseau Docker créé par le compose du projet

# Seules ces commandes sont autorisées (pas de "clean", qui viderait la base)
case "$COMMANDE" in
  info|migrate|validate) ;;
  *) echo "Commande refusée : $COMMANDE (autorisées : info, migrate, validate)"; exit 1 ;;
esac

case "$ENV_CIBLE" in
  prod) ;;
  *) echo "Usage : $0 prod <info|migrate|validate>"; exit 1 ;;
esac

# Lecture des identifiants dans le .env (jamais affichés)
set -a; source "$DOSSIER/.env"; set +a
BASE="$MYSQL_DATABASE"; UTILISATEUR="$MYSQL_USER"; MDP="$MYSQL_PASSWORD"

MIGRATIONS="$DEPOT/serveur/TGV_WorkFloor/src/main/resources/db/migration"
[[ -d "$MIGRATIONS" ]] || { echo "Dossier de migrations introuvable : $MIGRATIONS"; exit 1; }

# Garde-fou : sauvegarde automatique avant toute migration de la prod
# (pas de question interactive : le script tourne en SSH non interactif depuis la CI ;
#  si la sauvegarde échoue, set -e arrête tout et la migration n'a pas lieu)
if [[ "$COMMANDE" == "migrate" ]]; then
  "$ICI/sauvegarde.sh"
fi

echo ">>> Flyway $COMMANDE sur $BASE (migrations : $MIGRATIONS)"

# Flyway tourne dans un conteneur jetable, branché sur le réseau du projet :
# il joint MySQL par le nom de service "bdd", sans aucun port exposé.
FLYWAY_URL="jdbc:mysql://bdd:3306/$BASE?permitMysqlScheme=true&allowPublicKeyRetrieval=true" \
FLYWAY_USER="$UTILISATEUR" FLYWAY_PASSWORD="$MDP" \
docker run --rm --network "$RESEAU" \
  -e FLYWAY_URL -e FLYWAY_USER -e FLYWAY_PASSWORD \
  -e FLYWAY_LOCATIONS=filesystem:/flyway/sql \
  -e FLYWAY_VALIDATE_MIGRATION_NAMING=true \
  -v "$MIGRATIONS:/flyway/sql:ro" \
  "$FLYWAY_IMAGE" "$COMMANDE"
