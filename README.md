<div align="center">
  <h1>🎯 3MB Events</h1>
  <p><b>Plateforme complète de création, gestion et billetterie d'événements</b></p>
  <p><i>API Spring Boot, Frontend Angular, App Mobile Expo (Dépôt séparé)</i></p>

  <img src="https://img.shields.io/badge/Spring_Boot-4.1-6DB33F?style=for-the-badge&logo=spring-boot&logoColor=white" />
  <img src="https://img.shields.io/badge/Java-21-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white" />
  <img src="https://img.shields.io/badge/Angular-21-DD0031?style=for-the-badge&logo=angular&logoColor=white" />
  <img src="https://img.shields.io/badge/PostgreSQL-16-316192?style=for-the-badge&logo=postgresql&logoColor=white" />
  <img src="https://img.shields.io/badge/Docker-Compose-2496ED?style=for-the-badge&logo=docker&logoColor=white" />
</div>

<br/>

## 📖 À propos du projet

**3MB Events** est une solution B2B2C de gestion d'événements conçue pour centraliser le cycle de vie de conférences, séminaires, concerts et formations. 
La plateforme permet aux organisateurs de créer des événements, de gérer la vente de billets en ligne, et d'assurer un contrôle d'accès sur place le jour J à l'aide d'une application mobile dédiée pour les hôtes.

Ce dépôt (**Monorepo**) contient :
- 🖥️ **Frontend Angular** (Espace public, organisateur et admin)
- ⚙️ **API Backend Spring Boot REST** (Logique métier, paiements Stripe, emails Resend)

> 📱 **Note :** L'application mobile (React Native / Expo) destinée au personnel d'accueil (Hosts) pour le scan des QR codes se trouve dans un dépôt séparé (`3MB_MOBILE`).

## ✨ Fonctionnalités Principales

### 🏢 Espace Organisateur
- **Tableau de bord SaaS (Bento-box UX)** : Suivi en temps réel des revenus, des inscriptions et de la jauge de scan.
- **Gestion d'Événements** : Cycle complet (Brouillon, Publié, Complet, etc.), allocation de lieux via carte interactive.
- **Billetterie & Inscriptions** : Types de billets (Standard, VIP, Early Bird, etc.), génération de lien d'inscription public.
- **Paiements & Facturation** : Intégration transparente de Stripe Checkout.
- **Équipe sur le terrain** : Invitation et assignation d'hôtes pour le scan des billets.
- **Notifications Temps Réel** : Alertes VIP/VVIP lors des scans à la porte via SSE (Server-Sent Events).

### 🎟️ Espace Participant (Public)
- **Inscription Fluide** : Inscription avec ou sans paiement via un lien partagé.
- **Billets Numériques** : Billet e-ticket nominatif avec QR Code intégré, envoyé par mail (PDF).

### 👮‍♂️ Espace Admin
- **Gestion des utilisateurs** : Administration des comptes, rôles et suspensions.
- **Rapports et Audit** : Journal d'audit complet, export des données en PDF et Excel.

## 🛠️ Stack Technique

* **Backend** : Java 21, Spring Boot 4.1, Spring Security, Spring Data JPA, Flyway.
* **Base de données** : PostgreSQL 16.
* **Frontend** : Angular 21, TypeScript, Tailwind CSS 4, NgRx Signals, RxJS.
* **Intégrations** : Stripe (Paiements), Resend (Emails), Nominatim (Géocodage), Auth (JWT, TOTP 2FA, Google OAuth).
* **Déploiement** : Docker & Docker Compose, GitLab CI/CD, Nginx.

## 📁 Structure du projet

```text
3MB EVENTS/
├── backend/                 # API REST Spring Boot 4 / Java 21
├── frontend/                # SPA Angular 21 (Tableau de bord, UI Public)
├── docker-compose.yml       # Configuration pour lancer les services (DB + API + Web)
├── scripts/                 # Scripts ops & CI/CD
└── .env.example             # Modèle des variables d'environnement
```

📚 **Documentation détaillée :**
- [Documentation Backend](backend/README.md)
- [Documentation Frontend](frontend/README.md)
- [Contexte / Architecture Globale](CONTEXTE-RAPPORT-STAGE.md)

## 🚀 Démarrage rapide (Docker)

Cette méthode lance PostgreSQL, l'API Spring Boot et le Frontend web ensemble dans des conteneurs.

1. **Configuration de l'environnement** à la racine du projet :
   ```bash
   cp .env.example .env
   ```
   *(Remplissez impérativement les variables critiques dans le `.env` : identifiants DB, `APP_JWT_SECRET`, `APP_TOTP_ENCRYPTION_KEY`, Clés Stripe/Resend).*

2. **Lancement des services** :
   ```bash
   docker compose up -d
   ```

3. **Accès aux services** :
   - 🌐 **Web UI** : [http://localhost:8088](http://localhost:8088)
   - ⚙️ **API** : [http://localhost:8080](http://localhost:8080)
   - 📖 **Swagger / OpenAPI** : [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html)

## 💻 Développement en local

Si vous souhaitez développer sans lancer les images Docker de l'app :

### Lancer la base de données uniquement
```bash
docker compose up db -d
```

### Backend (Spring Boot)
Assurez-vous d'avoir le `.env` à la racine. Pour communiquer avec le serveur de développement Angular, ajoutez `APP_FRONTEND_URL=http://localhost:4200` dans votre `.env`.
```bash
cd backend
./mvnw spring-boot:run
```

### Frontend (Angular)
Ouvrez un autre terminal :
```bash
cd frontend
npm install
ng serve
```
Accès à l'UI sur [http://localhost:4200](http://localhost:4200). 
*(Vérifiez que `APP_CORS_ORIGINS` dans `.env` inclut `http://localhost:4200`)*

## 🔑 Comptes de démonstration (Profil de développement)

Le profil `dev` (activé par défaut en local) injecte des données via Flyway :

| Rôle | Email | Mot de passe |
|------|-------|--------------|
| **ADMIN** | `admin@3mb.com` | `Password123!` |
| **ORGANISATEUR** | `organizer@3mb.com` | `Password123!` |

> Pour vous connecter en tant qu'**HÔTE**, connectez-vous avec l'organisateur, allez dans l'onglet "Hôtes", envoyez-vous une invitation par e-mail et activez le compte via le lien reçu.

## 👤 Auteur
<table>
  <tr>
    <td align="center">
      <strong>Yassine Atiki</strong><br/>
    </td>
  </tr>
</table>

---
*Projet développé pour 3MB Technologie.*
