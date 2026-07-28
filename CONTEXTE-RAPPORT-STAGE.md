# 3MB Events — Contexte projet pour rapport de stage

> **Document de référence** destiné aux agents IA et rédacteurs de rapport de stage.  
> Il décrit le projet tel qu’il existe dans ce dépôt, sans supposer de connaissances préalables.

---

## 1. Présentation générale

**3MB Events** est une plateforme web de **gestion d’événements** permettant à des organisateurs de créer, publier et administrer des événements, de gérer les inscriptions et la billetterie, d’envoyer des billets avec QR code, et de suivre les statistiques. Une application **mobile organisateur** (hors de ce dépôt) couvre notamment le **scan des billets à l’entrée** ; l’application web se concentre sur la gestion back-office et les parcours publics (inscription en ligne, consultation de billet).

| Élément | Détail |
|---------|--------|
| **Nom** | 3MB Events |
| **Type** | Monorepo (backend API + frontend SPA) |
| **Auteur / porteur** | Yassine Atiki |
| **Production** | https://3mb-events.online |
| **Emails transactionnels** | noreply@3mb-events.online (domaine vérifié Resend) |

---

## 2. Problématique et objectifs métier

Les organisateurs d’événements (conférences, formations, concerts, etc.) ont besoin d’un outil unique pour :

- **Centraliser** la création et le cycle de vie des événements (brouillon → publication → clôture).
- **Vendre ou distribuer** des places en ligne, avec ou sans paiement.
- **Identifier** chaque participant via un billet nominatif avec **QR code**.
- **Contrôler l’accès** le jour J (validation à l’entrée — principalement via l’app mobile).
- **Piloter** les inscriptions, remboursements et statistiques depuis un tableau de bord.

La plateforme répond à ce besoin en séparant clairement :

- **Espace organisateur** (web) : création d’événements, inscriptions, billetterie, exports, stats.
- **Espace administrateur** (web) : utilisateurs, journal d’audit, rapports globaux.
- **Parcours public** (web, sans compte) : inscription via lien tokenisé, consultation de billet via QR.
- **Contrôle d’accès terrain** (mobile organisateur, API partagée) : scan et validation des billets.

---

## 3. Architecture technique

### 3.1 Vue d’ensemble

```
┌─────────────────────────────────────────────────────────────────┐
│                        Utilisateurs                              │
│  Organisateur / Admin (web)  │  Participant (lien public)       │
└──────────────┬───────────────────────────────┬──────────────────┘
               │                               │
               ▼                               ▼
┌──────────────────────────┐    ┌──────────────────────────────┐
│  Frontend Angular (SPA)  │    │  Pages publiques              │
│  nginx :80 / :8088       │    │  /inscription/:token          │
│  proxy /api → backend    │    │  /billet?qr=…&eventId=…       │
└──────────────┬───────────┘    └──────────────┬───────────────┘
               │                               │
               └───────────────┬───────────────┘
                               ▼
               ┌───────────────────────────────┐
               │  Backend Spring Boot REST API │
               │  JWT + refresh opaque         │
               │  Port 8080                    │
               └───────────────┬───────────────┘
                               │
               ┌───────────────┼───────────────┐
               ▼               ▼               ▼
         PostgreSQL 16    Stripe API    Resend (email)
         Flyway migrations  Checkout     Domaine vérifié
                            Google OAuth  Nominatim (géocode)
                            TOTP 2FA
```

### 3.2 Structure du dépôt

```
3MB EVENTS/
├── backend/                 # API REST Spring Boot 4 / Java 21
│   ├── src/main/java/       # Contrôleurs, services, sécurité, domaine
│   ├── src/main/resources/  # application.yml, migrations Flyway
│   ├── Dockerfile
│   └── docs/                # Contrat API frontend
├── frontend/                # SPA Angular 21
│   ├── src/app/             # Features, core API, layouts, UI
│   ├── public/              # Assets statiques (logo, favicon)
│   ├── nginx.conf           # Reverse proxy /api en production
│   └── Dockerfile
├── docker-compose.yml       # db + api + web
├── .env / .env.example      # Configuration unique (racine)
├── .gitlab-ci.yml           # CI/CD build → Docker Hub → déploiement VM
└── README.md
```

### 3.3 Stack technique

| Couche | Technologies |
|--------|--------------|
| **Backend** | Java 21, Spring Boot 4.1, Spring Security, Spring Data JPA, Flyway, PostgreSQL 16 |
| **API docs** | Springdoc OpenAPI (Swagger UI) |
| **Auth** | JWT (accès ~15 min) + refresh token opaque, BCrypt, TOTP 2FA, Google OAuth |
| **Paiement** | Stripe Checkout (sessions) |
| **Email** | Resend (billets PDF, reset password, rappels) |
| **PDF billets** | OpenPDF |
| **Rapports admin** | Apache POI (Excel), OpenPDF (PDF) |
| **Frontend** | Angular 21, TypeScript, Tailwind CSS 4, RxJS, NgRx Signals |
| **Cartes** | Leaflet + proxy Nominatim côté backend |
| **QR codes** | Bibliothèque `qrcode` (affichage web), codes `TKT-…` côté backend |
| **Conteneurisation** | Docker, Docker Compose |
| **CI/CD** | GitLab CI → Docker Hub → déploiement SSH sur VM Azure (Ubuntu) |

---

## 4. Rôles utilisateurs

| Rôle | Description | Accès principal |
|------|-------------|-----------------|
| **ADMIN** | Supervision plateforme | Utilisateurs, journal d’audit, rapports, catégories |
| **ORGANIZER** | Créateur d’événements | Tableau de bord, événements, inscriptions, billetterie, lieux, hôtes, remboursements |
| **HOST** | Personnel d’accueil (invité par l’organisateur) | App mobile uniquement : événements assignés, scan / validation des billets |
| **PARTICIPANT** | Inscrit à des événements | Profil, inscriptions (API ; UI participant limitée dans le web actuel) |

Les organisateurs doivent renseigner une **organisation** à l’inscription. L’accès aux routes `/organisateur/*` est protégé par des guards Angular et `@PreAuthorize` côté API.

---

## 5. Fonctionnalités principales

### 5.1 Authentification et sécurité

- Connexion email / mot de passe, inscription organisateur.
- **Google Sign-In** (ID token côté client).
- **Double authentification TOTP** (Google Authenticator, etc.) — secrets chiffrés au repos.
- Refresh token opaque (hashé en base), révocation au logout ou suspension.
- Réinitialisation mot de passe par email (lien vers `/auth/reinitialiser/{token}`).
- **Comptes hôte** : créés par l’organisateur (pas d’auto-inscription) ; invitation par email avec lien `/auth/activer-hote/{token}` (48 h) pour définir le mot de passe.
- CORS configurable, profils Spring `dev` / `prod`.

### 5.1bis Gestion des hôtes (organisateur)

- Page web **Hôtes** (`/organisateur/hotes`) : inviter un membre d’équipe (prénom, nom, email) et l’assigner à un ou plusieurs événements **PUBLIE** / **COMPLET**.
- Assignations modifiables après création ; désactivation / réactivation ; renvoi d’invitation si compte en attente.
- Tables `event_host_assignments` et `host_activation_tokens` (migration Flyway V12).
- API organisateur : `GET/POST /api/organizer/hosts`, assignations, statut, renvoi invitation.
- API mobile hôte : `GET /api/host/events` (événements scannables assignés).
- Validation billet et stats scan : rôle **HOST** autorisé si assigné à l’événement.

### 5.2 Gestion des événements (organisateur)

- Assistant de création (wizard) : infos, lieu, billetterie, participants.
- Statuts : `BROUILLON`, `EN_REVISION`, `PUBLIE`, `COMPLET`, `ANNULE`, `ARCHIVE`.
- Duplication, modification, suppression, image de couverture.
- Catégories et lieux (venues) avec géolocalisation (carte Leaflet, géocodage via proxy backend).
- Tableau de bord : revenus, inscriptions, événement du jour, compteur d’entrées validées (stats API, alimenté par l’app mobile).

### 5.3 Inscriptions et billetterie

- **Inscriptions manuelles** par l’organisateur (formulaire ou import Excel/CSV).
- **Lien d’inscription public** tokenisé : `/inscription/{token}` — activation / révocation par l’organisateur.
- Types de billets : STANDARD, VIP, GRATUIT, EARLY_BIRD, GROUPE — avec prix, quota, places vendues.
- Règle métier : **un email = une inscription active** par événement.
- Statuts inscription : PENDING, CONFIRMED, WAITLIST, CANCELLED, ATTENDED, REFUNDED.

#### Logique du lien d’inscription public

- Chaque événement peut avoir un **token secret** et un flag **actif / inactif** en base.
- **Activation** : génération du token + lien partageable ; le serveur accepte les requêtes publiques associées.
- **Révocation** : token supprimé + flag inactif ; toute visite sur l’ancienne URL est refusée (sans supprimer les inscriptions déjà créées).
- **Réactivation** : nouveau token → nouveau lien à repartager.

### 5.4 Paiement (Stripe)

- Événements payants : redirection **Stripe Checkout** après inscription publique.
- Confirmation via `session_id` au retour sur la page d’inscription.
- Intentions de paiement persistées ; annulation automatique des inscriptions PENDING non payées (scheduler).

### 5.5 Billets et QR codes

- Génération de billets nominatifs avec code `TKT-{uuid}`.
- **Email PDF** du billet (Resend) — envoi unitaire ou en masse par l’organisateur.
- QR code encodant une URL publique : `/billet?qr=TKT-…&eventId=…`
- Page billet participant : affichage infos + QR (consultation uniquement).
- **Validation à l’entrée** : API `POST /api/tickets/validate` — utilisée par l’**app mobile**, pas par le scanner web (retiré de l’interface web).

### 5.6 Remboursements

- Demandes et traitement côté organisateur (REQUESTED → APPROVED / REJECTED → PROCESSED).

### 5.7 Administration

- Gestion utilisateurs (rôle, statut, suspension).
- **Journal d’audit** : actions tracées (création événement, activation lien public, changement statut, etc.).
- **Exports rapports** PDF / Excel (stats agrégées).

### 5.8 Tâches planifiées (backend)

- Rappels email avant événements (`EventReminderScheduler`).
- Expiration des inscriptions en attente de paiement (`PendingRegistrationExpiryScheduler`).

---

## 6. Parcours utilisateur typiques

### Organisateur — publier un événement payant

1. Connexion → tableau de bord organisateur.
2. Création événement (wizard) : titre, dates, lieu, capacité, types de billets.
3. Publication (statut PUBLIE).
4. Activation du **lien d’inscription public** → partage du lien.
5. Suivi des inscriptions en temps réel ; envoi des billets par email.
6. Le jour J : validation des entrées via **app mobile** ; suivi du compteur sur le web.

### Participant — s’inscrire sans compte

1. Ouvre le lien `/inscription/{token}`.
2. Choisit un type de billet, saisit nom / email / téléphone.
3. Si payant → Stripe Checkout → retour confirmation.
4. Reçoit (ou recevra) le billet PDF par email.
5. Présente le QR code à l’entrée ; peut aussi rouvrir `/billet?qr=…` depuis son téléphone.

---

## 7. Modèle de données (concepts clés)

Entités principales en PostgreSQL (schéma géré par **Flyway**, 12 migrations) :

- **User**, **Organization** — comptes et structure organisateur.
- **Event**, **Category**, **Venue** — catalogue et lieux.
- **TicketType**, **Ticket** — offres et billets émis.
- **Registration** — inscription d’un participant (email, statut, source PUBLIC ou interne).
- **PaymentIntent** — lien avec session Stripe Checkout.
- **Refund** — remboursements.
- **RefreshToken**, **PasswordResetToken**, **TotpSecret** — sécurité.
- **AuditLog** — traçabilité admin.

Champs notable sur **Event** : `public_registration_token`, `public_registration_enabled` pour le lien d’inscription.

---

## 8. Intégrations externes

| Service | Usage |
|---------|--------|
| **Stripe** | Paiement en ligne (clés test/prod via variables d’environnement) |
| **Resend** | Emails transactionnels depuis `noreply@3mb-events.online` |
| **Google OAuth** | Connexion sans mot de passe |
| **OpenStreetMap Nominatim** | Géocodage (proxy backend pour éviter CORS navigateur) |

---

## 9. Configuration et déploiement

### Configuration

- **Un seul fichier `.env` à la racine** pour Docker Compose et Spring Boot (plus de `backend/.env`).
- Variables sensibles : JWT, TOTP, DB, Stripe, Resend, CORS, URL frontend.
- Profil `prod` en production ; `dev` en local avec données de démo (Flyway seed).

### Docker Compose (local ou VM)

Services : `db` (PostgreSQL), `api` (Spring Boot), `web` (nginx + Angular build).  
Images publiées : `yassineatq/3mb-events-backend`, `yassineatq/3mb-events-frontend`.

### CI/CD GitLab

Pipeline sur branche `main` :

1. **build** — Maven (backend) + npm (frontend)
2. **docker** — build et push Docker Hub
3. **deploy** — SSH sur VM Azure, `docker compose pull && up -d`

Variables CI : identifiants Docker Hub, clé SSH, IP et user serveur.

---

## 10. Séparation web / mobile

| Fonctionnalité | Web (ce dépôt) | Mobile organisateur |
|----------------|----------------|---------------------|
| CRUD événements, stats, exports | ✅ | — |
| Inscription publique, page billet | ✅ | — |
| Envoi emails / PDF billets | ✅ | — |
| **Scan caméra à l’entrée** | ❌ (retiré) | ✅ (organisateur ou hôte assigné) |
| Validation QR (`/api/tickets/validate`) | API disponible | Consommée par mobile (ORGANIZER / HOST) |
| Gestion des hôtes (invitation, assignations) | ✅ `/organisateur/hotes` | Connexion hôte + liste événements assignés |

Le backend REST est **partagé** ; le web et le mobile sont deux clients du même API.

---

## 11. Qualité, tests et documentation

- Tests backend avec **Testcontainers** (PostgreSQL).
- Contrat API documenté : `backend/docs/frontend-api-contract.md`.
- Swagger : `/swagger-ui.html` en environnement API.
- Actuator : health checks pour orchestration Docker.

---

## 12. Angles utiles pour un rapport de stage

Un rédacteur peut structurer le rapport autour de :

1. **Contexte et cahier des charges** — plateforme événementielle B2B2C, public cible organisateurs marocains / francophones.
2. **Analyse et conception** — architecture monorepo, modèle de domaine, séparation des rôles, parcours public vs authentifié.
3. **Réalisation technique** — stack moderne (Spring Boot 4, Angular 21), patterns REST, JWT, Flyway, intégrations Stripe/Resend.
4. **Sécurité** — auth multi-facteurs, tokens, CORS, validation ownership, audit trail.
5. **DevOps** — conteneurisation, pipeline CI/CD, déploiement cloud (Azure VM), gestion des secrets.
6. **Fonctionnalités métier démontrables** — lien d’inscription tokenisé, billetterie QR, paiement, emails PDF.
7. **Limites et évolutions** — app mobile pour le scan, éventuelle app participant dédiée, montée en charge, monitoring.

---

## 13. Comptes de démonstration (profil dev)

| Email | Mot de passe | Rôle |
|-------|--------------|------|
| admin@3mb.com | Password123! | ADMIN |
| organizer@3mb.com | Password123! | ORGANIZER |

*(Données seed Flyway — environnement de développement uniquement.)*

---

## 14. Glossaire

| Terme | Signification |
|-------|---------------|
| **Billet / Ticket** | Droit d’entrée nominatif avec QR code unique |
| **Inscription / Registration** | Réservation d’une place pour un participant |
| **Type de billet** | Offre tarifaire (VIP, Early Bird, etc.) avec quota |
| **Lien d’inscription** | URL publique tokenisée pour s’inscrire sans compte |
| **Token public** | Identifiant secret lié à un événement pour autoriser l’inscription en ligne |
| **Scan / validation** | Vérification du QR à l’entrée, marquage billet USED |
| **Organisateur** | Utilisateur créant et gérant ses événements |

---

## 15. Références dans le dépôt

| Fichier | Contenu |
|---------|---------|
| `README.md` | Démarrage rapide Docker / dev |
| `backend/README.md` | API, variables, checklist prod |
| `backend/docs/frontend-api-contract.md` | Contrat REST complet |
| `.env.example` | Liste des variables d’environnement |
| `docker-compose.yml` | Orchestration des services |
| `.gitlab-ci.yml` | Pipeline CI/CD |

---

*Dernière mise à jour du contexte : juillet 2026 — aligné sur l’état du dépôt et le déploiement production https://3mb-events.online.*
