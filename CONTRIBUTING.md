# Contribuer à 3MB Events



Ce guide complète le [README](README.md) et les guides du [backend](backend/README.md) et du [frontend](frontend/README.md).



## Préparer le projet

Prérequis : Git, Java 21, Node.js 22 et npm, Docker et Docker Compose. Le backend Spring Boot utilise le wrapper Maven ; le frontend utilise Angular 21 et la base est PostgreSQL 16.

Cloner avec `git clone https://github.com/Yassine-Atiki/3MB-Events.git`, puis `cd 3MB-Events`. À la racine, copier `.env.example` vers `.env` pour un usage local et suivre le README pour les valeurs nécessaires et le démarrage Docker ou le développement local. Ne jamais versionner ce fichier.

## Branche de travail

Vérifier `git status` et conserver les changements en cours. Depuis une copie propre, utiliser `git switch main`, puis `git pull --ff-only origin main` et `git switch -c feature/description-courte`. Ne pas travailler ni pousser directement sur `main`.

Une branche par sujet, en minuscules avec des tirets : `feature/`, `fix/`, `docs/` ou `chore/` selon le changement, par exemple `feature/github-actions-ci` ou `docs/contribution-guide`. Utiliser son identité Git et son compte GitHub personnels.

## Conventional Commits

Utiliser `type(scope): description` (scope facultatif), avec une description concise et un contenu utile. Types courants : `feat` (fonctionnalité), `fix` (correction), `docs`, `chore`, `test` et `ci`. Exemple : `docs: add project contribution guidelines`. Pour une rupture de compatibilité, ajouter `!` ou un pied `BREAKING CHANGE:`.

## Vérifications et Pull Request

Avant le commit, relire `git status` et `git diff`, exécuter les tests adaptés au changement et actualiser la documentation si nécessaire. Dans `backend`, `./mvnw verify` (Windows : `.\mvnw.cmd verify`) lance les vérifications Maven ; les tests d'intégration utilisent Testcontainers et nécessitent Docker.

Dans `frontend`, utiliser `npm ci`, puis `npm test -- --watch=false` et `npm run build`. Le workflow GitHub Actions exécute aussi `mvn -B -ntp clean verify` dans `backend` et ces vérifications frontend pour les PR vers `main`.

Ajouter les fichiers concernés, vérifier `git diff --cached`, puis créer un commit explicite et pousser la branche avec `git push -u origin NOM-DE-BRANCHE`. Sur GitHub, ouvrir une Pull Request de cette branche vers `main` ; renseigner son objectif, les changements, les tests et les impacts, puis demander la revue de Yassine.

Sur la PR, consulter l'onglet Checks ou Actions, corriger les échecs et attendre la réussite de toutes les vérifications CI. Répondre aux commentaires et attendre la validation de Yassine avant toute fusion ; une CI en attente ou en échec ne permet pas de fusionner.

## Secrets et fichiers d'environnement

Ne jamais committer ni partager de mots de passe, clés, jetons ou fichiers `.env` locaux dans le code, les logs, captures ou PR. Le `.gitignore` exclut les fichiers locaux ; ne pas forcer leur ajout. Les fichiers `.env.example` suivis ne doivent contenir que des exemples sans secrets réels.

Si un secret est exposé, prévenir rapidement le responsable par un canal privé et le révoquer ou le remplacer. Supprimer simplement le fichier ne retire pas le secret de l'historique Git.
