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
4. `sae-deploy` (le lanceur fixe) vérifie les arguments, fait `git pull --ff-only` de `main`
   dans `depot-prod`, puis exécute `deploy/sae-deploy.sh` tel qu'il vient d'être récupéré.
5. `deploy/sae-deploy.sh` lance `deploy/migrationBDD.sh` (sauvegarde, `migrate`, puis `validate`),
   récupère la nouvelle image de l'API et redémarre son conteneur.

## Scripts de la VM

Les scripts sont dans [`deploy/`](../deploy/) et s'exécutent **directement depuis le clone**
`~/Documents/sae-s5/depot-prod` : une modification mergée dans `main` est appliquée au
déploiement suivant, sans rien recopier.

| Script | Emplacement sur la VM | Rôle |
|---|---|---|
| `lanceur-sae-deploy.sh` | copié dans `/usr/local/bin/sae-deploy` (root) | Point d'entrée du compte `deploy` : vérifie `info`/`migrer` et `prod`, fait le `git pull` de `main`, puis lance `deploy/sae-deploy.sh`. |
| `sae-deploy.sh` | dans le clone | Logique du déploiement : migrations puis mise à jour de l'API. |
| `migrationBDD.sh` | dans le clone | Lance Flyway (`info`, `migrate`, `validate`) dans un conteneur jetable. `clean` est refusé. Sauvegarde automatique avant `migrate`. |
| `sauvegarde.sh` | dans le clone | Dump compressé de la base de prod dans `backups/`, en gardant les 10 plus récents. |

Le `git pull` est fait par le lanceur, **avant** de lancer le script du dépôt : bash lit un
script au fur et à mesure, il ne faut pas le réécrire pendant son exécution.

Seul le lanceur est à réinstaller à la main s'il change :

```bash
sudo install -o root -g root -m 0755 deploy/lanceur-sae-deploy.sh /usr/local/bin/sae-deploy
```

### Sécurité

Tout ce qui est mergé dans `main` sous `deploy/` s'exécute sur la VM avec le compte `user`.
Garde-fous : protection de la branche `main` (PR + revue obligatoires),
[`CODEOWNERS`](../.github/CODEOWNERS) sur `deploy/` et les workflows, et approbation manuelle
de l'environnement `production`.

## Secrets GitHub (environnement `production`)

| Secret | Contenu |
|---|---|
| `VM_SSH_KEY` | Clé privée SSH du compte `deploy` |
| `VM_KNOWN_HOSTS` | Empreinte de la VM, pour refuser un serveur usurpé |
| `VM_HOST`, `VM_PORT`, `VM_USER` | Adresse, port SSH et compte de connexion |

La publication sur ghcr.io utilise le `GITHUB_TOKEN` fourni par GitHub : aucun secret à créer.
La VM doit en revanche être connectée une fois à ghcr.io (`docker login ghcr.io`) si le paquet
est privé.
