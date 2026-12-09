# Suivi de l'usage de l'IA - Session du 1er Octobre 2026

## 1. Contexte & Outillage IA (`IA001`)

* **Projet :** SAE S5.A.01 - Gestion de tournée de livraison (T.G.V)
* **Périmètre :** Spécification du besoin & Product Backlog (Interface Livraison Mobile)
* **Outil IA utilisé :** Gemini 3 Flash (Interface Web)
* **Rôle de l'IA :** Assistant Product Owner / Business Analyst

## 2. Résumé de la session (`IA002`)

* **Tâches réalisées :**
  * Analyse du cahier des charges et extraction des exigences fonctionnelles de l'interface mobile.
  * Rédaction des User Stories (US01 à US08) au format *Étant donné / Quand / Alors*.
  * Identification des US implicites et techniques (US09 à US14) pour enrichir le GitHub Project.
  * Proposition d'un découpage et priorisation par Sprints.
* **Volume d'échange estimé :** \~9 500 tokens

## 3. Bilan d'usage (Évaluation +/-)

* **Points forts (+) :** Structuration immédiate des User Stories dans le formalisme attendu, gain de temps sur le cadrage fonctionnel, et identification pertinente des contraintes techniques implicites (mode déconnecté, gestion de l'API).
* **Vigilance (-) :** Nécessité de valider humainement la priorité des Sprints pour adapter le périmètre aux capacités réelles de l'équipe.
---

# Suivi de l'usage de l'IA - Session du 7 décembre 2026

## 1. Contexte & Outillage IA (`IA001`)

* **Projet :** SAE S5.A.01 - Gestion de tournée de livraison (T.G.V)
* **Périmètre :** Interface Atelier (serveur Spring Boot / Thymeleaf), feature A7 « Suivi de l'état des pièces »
* **Outil IA utilisé :** Claude Code (Claude Opus 5.5), application de bureau
* **Rôle de l'IA :** Relecteur de code et assistant au refactoring (aucun commit ni push par l'IA)

## 2. Résumé de la session (`IA002`)

* **Tâches réalisées :**
  * Analyse de la feature A7 face à la maquette Figma (lecture seule) et aux composants existants.
  * Suppression des redondances : composant atomique `champsCaches` (partagé par `barreRecherche` et
    `changerEtat`). Les changements CSS proposés (classe unique de libellé masqué, taille `petit` du `select`)
    ont été annulés à la demande de l'équipe : le CSS reste celui d'origine.
  * Côté Java : libellés et tons des états dans `EtatPiece`, `MessageFlash` utilisé par tous les
    contrôleurs, découpage en pages commun (`PageDeListe`), DTO communs `Option` et `Onglet`.
  * Stories de la librairie (`champsCaches`, `changerEtat`, feature pièces),
    tests `SuiviPieceControllerTest`, `PageDeListeTest` et `LibrairieControllerTest` (32 tests au vert).
* **Durée :** environ 1 h 30
* **Volume d'échange estimé :** non mesuré précisément (ordre de grandeur : quelques centaines de milliers de tokens,
  lecture du code comprise)

## 3. Bilan d'usage (Évaluation +/-)

* **Points forts (+) :** repérage rapide des doublons répartis dans plusieurs fichiers (CSS, templates, services),
  refactoring vérifié par les tests et la librairie de composants.
* **Vigilance (-) :** les choix de conception (DTO communs, enum enrichie) restent à valider par l'équipe avant le
  commit ; le connecteur Figma n'étant pas connecté, la maquette a été lue visuellement.

---

# Suivi de l'usage de l'IA - Session du 7 décembre 2026 (suite)

## 1. Contexte & Outillage IA (`IA001`)

* **Projet :** SAE S5.A.01 - Gestion de tournée de livraison (T.G.V)
* **Périmètre :** Interface Atelier, back-end des US03 (création d'une commande) et US04 (modification et suppression)
* **Outil IA utilisé :** Claude Code (Claude Opus 5.5), application de bureau
* **Rôle de l'IA :** Développement du back-end et des tests (aucun commit ni push par l'IA)

## 2. Résumé de la session (`IA002`)

* **Tâches réalisées :**
  * Branchement des pages Commandes (A5, A6) sur MySQL : `CommandeService` lit les commandes, clients et
    exemplaires via JPA (nouveau `ClientRepository`, requêtes de recherche et de suppression).
  * US03 / US04 : création, modification et suppression (POST puis redirection, message, confirmation sur une page
    à part), règles « livraison un jeudi, pas dans le passé » et « commande non partie en livraison ».
  * Migration `V5__commande_remarque.sql` (remarque de la commande), puis `V6__suppression_commande_remarque.sql` qui
    la retire : le champ ne correspond pas à la maquette A6 ; formulaire, DTO, service et tests ajustés.
  * Libellés et tons des états portés par `EtatCommande` et `EtatExemplaire` (suppression du doublon `EtatPiece`).
  * Tests : `CommandeServiceTest` (H2) et `CommandeControllerTest` réécrit (52 tests au vert).
* **Durée :** environ 1 h 30
* **Volume d'échange estimé :** non mesuré précisément

## 3. Bilan d'usage (Évaluation +/-)

* **Points forts (+) :** respect du modèle existant (entités, repositories, tests du tableau de bord), règles métier
  couvertes par des tests sur base H2.
* **Vigilance (-) :** les migrations V5 et V6 n'ont pas été appliquées sur la base locale (Flyway les appliquera au démarrage) ;
  l'ajout de pièces à une commande reste à faire (catalogue / suivi des pièces).

