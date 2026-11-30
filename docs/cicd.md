# CI/CD

Un seul workflow, [`.github/workflows/bdd.yml`](../.github/workflows/bdd.yml), et un seul
environnement déployé : la **production** (branche `main`).

## Sur chaque pull request

| Job | Rôle |
|---|---|
| `migrations` (« Migrations Flyway ») | Rejoue les migrations de la branche cible puis celles de la PR sur un MySQL 8.4 jetable : `migrate`, `validate`, second passage sans effet. |
| `image-api` | Construit l'image Docker de l'API (`serveur/TGV_WorkFloor`) pour vérifier qu'elle compile. Rien n'est publié. |

## Après un merge dans `main`

1. `migrations` et `image-api` tournent à nouveau. `image-api` publie l'image sur
   `ghcr.io/th2rvl/tgv-workfloor`, taguée avec l'identifiant court du commit et `latest`.
2. Le job `deploiement-prod` attend l'**approbation manuelle** de l'environnement GitHub
   `production`, puis se connecte en SSH à la VM avec le compte `deploy` et envoie
   `migrer prod`.
3. La règle sudo `/etc/sudoers.d/sae-deploy` autorise `deploy` à lancer
   `/usr/local/bin/sae-deploy` en tant que `user`, et rien d'autre.
4. `sae-deploy` fait le `git pull`, lance `scripts/migrationBDD.sh` (`migrate` puis `validate`),
   puis récupère la nouvelle image de l'API et redémarre son conteneur.

## Scripts de la VM

Les sources sont dans [`deploy/`](../deploy/) et doivent être recopiées sur la VM après chaque
modification.

| Script | Installé sur la VM | Rôle |
|---|---|---|
| `sae-deploy.sh` | `/usr/local/bin/sae-deploy` | Point d'entrée unique du compte `deploy` : actions `info` et `migrer`, cible `prod` uniquement. |
| `migrationBDD.sh` | `scripts/migrationBDD.sh` | Lance Flyway (`info`, `migrate`, `validate`) dans un conteneur jetable. `clean` est refusé. |
| `sauvegarde.sh` | `scripts/sauvegarde.sh` | Dump compressé de la base de prod, en gardant les 10 plus récents. |

## Secrets GitHub (environnement `production`)

| Secret | Contenu |
|---|---|
| `VM_SSH_KEY` | Clé privée SSH du compte `deploy` |
| `VM_KNOWN_HOSTS` | Empreinte de la VM, pour refuser un serveur usurpé |
| `VM_HOST`, `VM_PORT`, `VM_USER` | Adresse, port SSH et compte de connexion |

La publication sur ghcr.io utilise le `GITHUB_TOKEN` fourni par GitHub : aucun secret à créer.
La VM doit en revanche être connectée une fois à ghcr.io (`docker login ghcr.io`) si le paquet
est privé.
