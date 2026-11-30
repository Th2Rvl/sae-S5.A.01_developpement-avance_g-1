#!/usr/bin/env bash
# =============================================================================
# Applique une commande Flyway sur la base de production.
# Usage : migrationBDD.sh prod <info|migrate|validate>
# =============================================================================
set -euo pipefail                       # arrêt immédiat à la moindre erreur

ENV_CIBLE="${1:-}"
COMMANDE="${2:-info}"
DOSSIER="$HOME/sae-s5"
FLYWAY_IMAGE="flyway/flyway:13.9.0"     # même version qu'en local et en CI
RESEAU="sae-s5_default"                 # réseau Docker créé par le compose du projet

# Seules ces commandes sont autorisées (pas de "clean", qui viderait la base)
case "$COMMANDE" in
  info|migrate|validate) ;;
  *) echo "Commande refusée : $COMMANDE (autorisées : info, migrate, validate)"; exit 1 ;;
esac

# Lecture des identifiants dans le .env
set -a; source "$DOSSIER/.env"; set +a

case "$ENV_CIBLE" in
  prod)
    BASE="$MYSQL_DATABASE"; UTILISATEUR="$MYSQL_USER"; MDP="$MYSQL_PASSWORD"
    MIGRATIONS="$DOSSIER/depot-prod/bdd/migrations" ;;
  *)
    echo "Usage : $0 prod <info|migrate|validate>"; exit 1 ;;
esac

# Garde-fou : confirmation manuelle avant toute migration de la prod
if [[ "$ENV_CIBLE" == "prod" && "$COMMANDE" == "migrate" ]]; then
  read -r -p "Migrer la PRODUCTION ($BASE) ? La sauvegarde est-elle faite ? (oui/non) " REPONSE
  [[ "$REPONSE" == "oui" ]] || { echo "Annulé."; exit 1; }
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