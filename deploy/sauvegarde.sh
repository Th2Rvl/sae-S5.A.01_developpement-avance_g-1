#!/usr/bin/env bash
# =============================================================================
# Sauvegarde de la base de PRODUCTION (appelée avant chaque migration de prod).
# Produit : backups/<base>_<date>.sql.gz  — conserve les 10 plus récentes.
# =============================================================================
set -euo pipefail                         # pipefail : un échec de mysqldump fait échouer le script

# Dossier du projet déduit de l'emplacement du script (sae-s5/depot-prod/deploy/)
DOSSIER="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
SAUVEGARDES="$DOSSIER/backups"
CONTENEUR="tgv-bdd"
A_CONSERVER=10

# Identifiants lus dans le .env (jamais affichés)
set -a; source "$DOSSIER/.env"; set +a

mkdir -p "$SAUVEGARDES"
chmod 700 "$SAUVEGARDES"                  # les dumps contiennent toutes les données : accès restreint

FICHIER="$SAUVEGARDES/${MYSQL_DATABASE}_$(date +%F_%H%M%S).sql.gz"
trap 'rm -f "$FICHIER"' ERR               # en cas d'échec, on ne laisse pas de sauvegarde incomplète

echo ">>> Sauvegarde de $MYSQL_DATABASE vers $FICHIER"

# Mot de passe transmis par variable d'environnement : invisible dans la liste des processus
export MYSQL_PWD="$MYSQL_ROOT_PASSWORD"
docker exec -e MYSQL_PWD "$CONTENEUR" \
  mysqldump -u root --single-transaction --routines --triggers "$MYSQL_DATABASE" \
  | gzip > "$FICHIER"

# Contrôles : archive valide et non vide
gzip -t "$FICHIER"
[[ -s "$FICHIER" ]] || { echo "Sauvegarde vide !"; exit 1; }

# Rotation : on ne garde que les $A_CONSERVER sauvegardes les plus récentes
ls -1t "$SAUVEGARDES"/"${MYSQL_DATABASE}"_*.sql.gz | tail -n +$((A_CONSERVER + 1)) | xargs -r rm --

echo ">>> Sauvegarde terminée ($(du -h "$FICHIER" | cut -f1))"
