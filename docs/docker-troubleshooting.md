# Diagnostic Docker en local

Ce guide concerne uniquement un environnement local. Exécuter les commandes depuis la racine du dépôt, avec le contexte Docker local. Ne pas les utiliser sur le serveur de production.


## Services et ports

Ports par défaut (hôte:conteneur) : `db` 5432:5432, `api` 8080:8080, `web` 8088:80. Les ports hôte peuvent varier selon la configuration locale.

## Installation et configuration

Vérifier les clients avec `docker --version` et `docker compose version`. `docker info` vérifie l'accès au daemon ; en cas d'erreur, vérifier Docker Desktop ou le service Docker local et le contexte (`docker context show`).

Valider la configuration avec `docker compose config --quiet`. Lire les erreurs et avertissements, en consultant le README et `.env.example` sans publier de secrets.

## État et journaux

`docker compose ps -a` affiche aussi les conteneurs arrêtés : relever l'état, la santé et le code de sortie. Une liste vide peut indiquer que la pile n'a pas été créée.

Consulter les derniers messages avec `docker compose logs --tail=100 db api web`, ou remplacer la liste par un seul service. Masquer les données sensibles avant tout partage.

## Conflits de ports

Si Docker indique qu'un port est déjà utilisé, vérifier les ports hôte effectifs et les processus locaux. Sous Windows, par exemple : `netstat -ano | findstr ":5432"` ; répéter avec `:8080` et `:8088` (ou les ports configurés). Repérer une adresse locale en écoute et son PID, puis identifier le processus avec `tasklist /FI "PID eq <PID>"` en remplaçant `<PID>`.

Sous Linux ou macOS, `lsof -nP -iTCP:5432 -sTCP:LISTEN` permet une vérification similaire ; remplacer 5432 par le port concerné. Ne pas arrêter un processus sans savoir à quoi il sert.

## Service qui ne démarre pas

Relever l'état, la santé et le code de sortie avec `docker compose ps -a`, puis chercher la première erreur dans les journaux du service. Vérifier les ports et la configuration locale documentée. `api` attend que `db` soit sain : examiner d'abord les journaux de `db`. `web` dépend de `api` et son contrôle de santé interroge `/health` dans le conteneur. Corriger la cause localement selon le README, puis revérifier l'état et les journaux sans supprimer les volumes ou données.
