# AppRecrutement (RecruitAI) — Plateforme de recrutement

Projet de fin de module (EMSI) : une plateforme de recrutement en **microservices** (Spring Boot / Spring Cloud) avec une
interface **React**. Les candidats déposent leur CV et postulent, les recruteurs publient des offres et évaluent les
candidatures avec l'aide d'une analyse IA du CV, les administrateurs supervisent la plateforme.

> Ce document donne le contexte et l'état actuel du projet pour qu'un nouveau développeur puisse démarrer et ajouter des
> fonctionnalités. Le détail de chaque sujet technique est dans le dossier [`docs/`](docs).

## Sommaire

1. [Fonctionnalités](#1-fonctionnalités)
2. [Architecture](#2-architecture)
3. [Démarrage rapide](#3-démarrage-rapide)
4. [Comptes de démonstration](#4-comptes-de-démonstration)
5. [Adresses et ports](#5-adresses-et-ports)
6. [Sécurité : qui fait quoi](#6-sécurité--qui-fait-quoi)
7. [Développer une fonctionnalité](#7-développer-une-fonctionnalité)
8. [Dépannage](#8-dépannage)
9. [État actuel, limites et pistes](#9-état-actuel-limites-et-pistes)
10. [Documentation détaillée](#10-documentation-détaillée)

## 1. Fonctionnalités

| Espace | Ce qu'on peut faire |
|---|---|
| **Visiteur** (sans compte) | Consulter les offres (avec filtres par ville, contrat, domaine, compétences) et les événements. |
| **Candidat** | Créer un compte, compléter son profil (photo, formations, expériences, projets, compétences), importer son CV (PDF), postuler, suivre ses candidatures, recevoir des notifications et des e-mails, discuter avec l'assistant IA (Gemini), voir son CV dans la page. |
| **Recruteur** | Créer/modifier/publier/archiver ses offres, consulter les candidatures reçues avec le score d'analyse IA, **voir le CV sans le télécharger**, changer le statut (le candidat est notifié par e-mail), utiliser l'assistant IA (Gemini, avec le contexte de ses candidatures). |
| **Administrateur** | Gérer les utilisateurs (création de comptes, activation/désactivation), superviser les offres, **gérer les événements (ajout, modification, suppression)**, consulter les rôles et permissions. |

Points techniques notables : analyse automatique du CV (score, compétences extraites), architecture événementielle avec
Kafka (saga de candidature, outbox/inbox, CQRS), authentification Keycloak (OIDC/PKCE), résilience (Resilience4j,
circuit breaker et limitation de débit à la gateway), pagination côté serveur, vérification de propriété des données.

## 2. Architecture

```
                         Navigateur (React, http://localhost:3000)
                                         │  nginx : /api/* → gateway
                                         ▼
 Keycloak ◄── JWT ──►  Gateway (8889) : validation du JWT, rôles, limitation de débit, circuit breakers
 (8080)                    │  ajoute X-User-Id / X-User-Roles / X-Via-Gateway
                           ▼
   ┌───────────────┬──────────────┬─────────────────┬──────────────┬────────────┬───────────────────┬──────────────────┐
   │ recruteur 8081│ candidat 8082│ administration  │ offre 8084   │ ia 8085    │ notification 8086 │ stockage 8087    │
   │ recruteurs_db │ candidats_db │ 8083            │ offres_db    │ ai_db      │ notifications_db  │ stockage_db+MinIO│
   │               │ (+CQRS)      │ administration_ │ (offres,     │ (Gemini,   │ (e-mails Mailpit) │ (CV, photos)     │
   │               │              │ db + Keycloak   │  événements) │  analyses) │                   │                  │
   └───────┬───────┴──────┬───────┴────────┬────────┴──────┬───────┴─────┬──────┴─────────┬─────────┴──────────────────┘
           └──────────────┴──── Kafka (événements : saga, outbox/inbox) ────┴────────────────┘
  Config Server (8888) : configuration centralisée, lue depuis la branche « configRepo » de GitHub
  Eureka (8761)        : annuaire des services (noms utilisés par OpenFeign)
```

### Structure du dépôt

```
AppRecrutement/
├── backend/                 Services Java (Maven multi-modules, parent com.emsi:apprecrutement-parent)
│   ├── config-server/  discovery-server/  gateway/
│   ├── recruteur-service/  candidat-service/  administration-service/
│   ├── offre-service/  ia-service/  notification-service/  stockage-service/
│   ├── contrat-event/       Module partagé : événements Kafka (contrats JSON)
│   └── Dockerfile           Image commune (argument SERVICE)
├── frontend/                React 19 + Vite + Tailwind (src/api, context, pages, components, lib)
├── docker/
│   ├── keycloak/recrutement-realm.json   Realm importé au premier démarrage (clients, rôles, comptes démo)
│   └── postgres/init.sql, seed-demo.sql, seed.sh   Création des bases et données de démonstration
├── docs/                    Documentation technique (voir §10)
└── docker-compose.yml       Lance toute la plateforme
```

La **configuration des services** n'est pas dans ce dossier : elle est dans la branche **`configRepo`** du même dépôt
GitHub (dossier `config-repo/`, fichiers `gateway.properties`, `offre-service.properties`, etc.). Le Config Server la lit
sur GitHub : **toute modification de configuration doit être poussée sur `configRepo`**, puis le config-server et le
service concerné redémarrés.

### Technologies

Java 17, Spring Boot 4.2, Spring Cloud 2026.0 (Config, Eureka, Gateway WebFlux, OpenFeign), Resilience4j, Hibernate 7 /
PostgreSQL 17, Kafka, Keycloak 26, MinIO (stockage S3), Mailpit (e-mails de test), Google Gemini (assistant et analyse),
React 19, Vite, Tailwind, Docker Compose.

## 3. Démarrage rapide

### Prérequis

- Docker Desktop (au moins 8 Go de RAM alloués : la plateforme lance une vingtaine de conteneurs).
- Git. Pour développer : JDK 17 + IntelliJ (backend), Node 20+ (frontend).

### Première installation

```bash
git clone https://github.com/abdoufk77/AppRecrutement.git
cd AppRecrutement
git checkout sohaib            # branche de travail

cp .env.example .env           # puis éditer .env (voir ci-dessous)
docker compose up -d --build   # 5 à 10 minutes la première fois
```

Contenu de `.env` (fichier **ignoré par Git, ne jamais le commiter**) :

| Variable | Rôle |
|---|---|
| `CONFIG_GIT_URI`, `CONFIG_GIT_LABEL` | Dépôt et branche d'où le Config Server lit la configuration (par défaut `configRepo`). |
| `CONFIG_GIT_USERNAME`, `CONFIG_GIT_PASSWORD` | Seulement si le dépôt est privé : identifiant GitHub + jeton d'accès personnel (jamais le mot de passe du compte). |
| `GEMINI_API_KEY`, `GEMINI_MODEL` | Clé gratuite créée sur https://aistudio.google.com (assistant IA et analyse de CV). Sans clé, la plateforme fonctionne : l'assistant retombe sur des réponses locales de démonstration. |

Chaque développeur crée **sa propre clé Gemini**.

### Données de démonstration

Un conteneur `seed` remplit automatiquement les bases (offres, événements, profils) dès que les tables existent. Les
données sont stockées dans le volume Docker `postgres-data` : elles **persistent** aux redémarrages. Elles ne sont
perdues qu'avec `docker compose down -v`, auquel cas le seed les recrée tout seul au démarrage suivant
(`docker compose logs seed` pour suivre l'opération).

### Commandes utiles

```bash
docker compose ps                              # état et santé des conteneurs
docker compose logs -f gateway                 # journaux d'un service
docker compose up -d --build offre-service     # reconstruire un seul service
docker compose up -d --build frontend          # reconstruire l'interface
docker compose restart frontend                # à faire après tout redémarrage de la gateway (nginx garde son adresse en cache)
docker compose down                            # arrêter (données conservées)
docker compose down -v                         # arrêter ET effacer toutes les données
```

### Développer sans reconstruire à chaque fois

- **Frontend** : `cd frontend && npm install && npm run dev` (http://localhost:5173, appelle l'API via le proxy Vite).
- **Backend** : ouvrir `backend/pom.xml` dans IntelliJ → *Reload All Maven Projects*. Compiler un module :
  `cd backend && mvn -q -pl offre-service -am package -DskipTests`.

## 4. Comptes de démonstration

Mot de passe de tous les comptes de démo : `Passw0rd!` (**environnement local uniquement**, défini dans
`docker/keycloak/recrutement-realm.json`).

| Rôle | Identifiant | E-mail |
|---|---|---|
| Administrateur | `demo-karim` | karim.idrissi@recruitai.ma |
| Recruteur | `demo-nadia` | nadia.benali@atlastech.ma |
| Recruteur | `demo-hicham` | h.berrada@marocdigitallab.ma |
| Recruteur | `demo-sara` | s.alami@finserve.ma |
| Candidat | `demo-salma` | salma.bennani@etu.um5.ac.ma |
| Candidat | `demo-youssef` | youssef.elamrani@etu.inpt.ac.ma |
| Candidat | `demo-kenza` | kenza.tazi@etu.emi.ac.ma |
| Candidat | `demo-omar` | omar.chraibi@etu.ensem.ac.ma |

N'importe qui peut aussi créer un compte candidat via « Inscription ». Les e-mails envoyés par la plateforme
(changement de statut) sont visibles dans Mailpit (http://localhost:8025), rien ne part vers l'extérieur.

## 5. Adresses et ports

| Élément | Adresse | Remarque |
|---|---|---|
| **Interface** | http://localhost:3000 | nginx, proxy `/api/` vers la gateway |
| Gateway (API) | http://localhost:8889 | point d'entrée unique de l'API |
| Keycloak | http://localhost:8080 | console `admin` / `admin` (dev), realm `recrutement` |
| Eureka | http://localhost:8761 | services enregistrés |
| Config Server | http://localhost:8888 | ex. `/gateway/default/configRepo` |
| PostgreSQL | localhost:5434 | `postgres` / `postgres` (pgAdmin) ; une base par service |
| Mailpit | http://localhost:8025 | boîte mail de test |
| Kafka UI | http://localhost:8090 | topics et messages |
| MinIO | http://localhost:9001 | console des fichiers (CV, photos) |
| Microservices | 8081 recruteur, 8082 candidat, 8083 administration, 8084 offre, **8095** ia (8085 dans Docker), 8086 notification, 8087 stockage | ports exposés pour le debug uniquement |

Bases PostgreSQL : `recruteurs_db`, `candidats_db`, `administration_db`, `offres_db`, `ai_db`, `notifications_db`,
`stockage_db` (+ `keycloak_db` pour Keycloak). Chaque service a son utilisateur (identifiants de développement dans
`config-repo/*.properties`). Le schéma est géré par Hibernate (`ddl-auto=update`).

## 6. Sécurité : qui fait quoi

- **Keycloak** authentifie (OIDC + PKCE, client `recrutement-frontend`) et porte les rôles `candidat`, `recruteur`,
  `administrateur`. Le frontend obtient un JWT.
- **La gateway est la seule à valider le JWT** (resource server) et à appliquer les règles par rôle
  (`gateway/.../security/SecurityConfig.java`). Elle transmet l'identité aux services par en-têtes (`X-User-Id`,
  `X-User-Email`, `X-User-Roles`, `X-Via-Gateway`) en supprimant ceux fournis par le client.
- **Les microservices n'ont pas de Spring Security** : ils font confiance à ces en-têtes (réseau interne Docker). Chaque
  service contient une classe `security/Acces` qui lit l'identité et fait respecter la **propriété des données** :
  un recruteur ne modifie que ses offres, un candidat ne lit que son profil, ses candidatures et ses notifications, etc.
  Les appels internes (OpenFeign) n'ont pas l'en-tête `X-Via-Gateway` et sont considérés comme de confiance.
- Ne jamais exposer les ports des microservices sur Internet (déploiement : seule la gateway et le frontend sont publics).
- **Secrets** : `.env`, clés API, mots de passe réels, jetons GitHub/Azure ne vont **jamais** dans Git. La clé Gemini reste
  côté serveur (ia-service), jamais dans le navigateur.

Règles par ressource et exemples : [`docs/PROPRIETE-PAGINATION-GATEWAY.md`](docs/PROPRIETE-PAGINATION-GATEWAY.md).

## 7. Développer une fonctionnalité

### Où mettre quoi

| Je veux… | Je modifie |
|---|---|
| Ajouter un champ / une règle métier | l'entité, le DTO, le service du microservice concerné (+ `frontend/src/api/mappers.js`) |
| Ajouter un endpoint | le contrôleur du service **et** la règle d'accès dans `gateway/.../SecurityConfig.java` ; si c'est un nouveau préfixe d'URL, la route dans `config-repo/gateway.properties` |
| Appeler un autre service | un client OpenFeign (`client/`), avec ses protections Resilience4j (voir `docs/RESILIENCE.md`) |
| Réagir à un événement métier | `contrat-event` (contrat), publication via outbox, consommation via inbox (voir `docs/EDA.md`) |
| Changer la configuration d'un service | le `.properties` dans la branche **`configRepo`**, puis push + redémarrage du config-server et du service |
| Ajouter une page | `frontend/src/pages/<espace>/`, la route dans `App.jsx`, le menu dans `components/Layouts.jsx` |
| Appeler l'API depuis React | `frontend/src/api/services.js` (appels), `mappers.js` (conversion), `context/StoreContext.jsx` (état et actions) |

### Conventions

- Code, commentaires et messages en **français**, un package par couche (`controller`, `service`, `repository`, `entity`,
  `dto`, `exception`, `security`, `client`...). Pas de Lombok. Erreurs en `ProblemDetail`.
- Listes paginées : `Pagination.de(page, taille, tri)` (100 par défaut, 200 max). Le corps reste un tableau JSON, les totaux
  sont dans les en-têtes `X-Total-Count`, `X-Total-Pages`, `X-Page`, `X-Page-Size` ; le frontend suit les pages tout seul.
- Création de compte : le compte Keycloak est créé d'abord, puis le profil métier avec son `keycloakId`.
- Les modifications de configuration et les secrets ne se mélangent pas : configuration → `configRepo`, secrets → `.env`.

### Workflow Git

- Branche de travail : `sohaib` (dépôt `AppRecrutement`) ; configuration : `configRepo`.
- Créer une branche par fonctionnalité, puis fusionner. Ne pas commiter `.env`, `*.log`, `*.txt` de test, `target/`, `node_modules/`.

### Tester l'API sans l'interface

Un client Keycloak de test (`recrutement-cli`) autorise le mot de passe en local :

```bash
TOKEN=$(curl -s -d client_id=recrutement-cli -d grant_type=password -d username=demo-nadia -d 'password=Passw0rd!' \
  http://localhost:8080/realms/recrutement/protocol/openid-connect/token | jq -r .access_token)
curl -H "Authorization: Bearer $TOKEN" http://localhost:8889/api/offres
```

## 8. Dépannage

| Symptôme | Cause et solution |
|---|---|
| `gateway` ou un service s'arrête avec `ConfigClientFailFastException` | Le Config Server n'était pas encore prêt : relancer `docker compose up -d`. |
| 502 dans le navigateur après un redémarrage de la gateway | nginx garde l'ancienne adresse : `docker compose restart frontend`. |
| 503 « service indisponible » passager | Circuit breaker de la gateway ouvert (~15 s) après un redémarrage : il se referme seul. |
| Une nouvelle route de la gateway renvoie 404 | `gateway.properties` modifié mais pas poussé sur `configRepo`, ou config-server/gateway non redémarrés. |
| 429 sur l'assistant IA | Limitation de débit (20 requêtes/min sur `/api/ia/`, 300 par 10 s en général). |
| Pas d'offres ni d'événements | Le seed n'a pas fini : `docker compose logs seed`, ou `docker compose up -d seed`. |
| L'assistant répond « version de démonstration » | `GEMINI_API_KEY` absente ou quota dépassé : réponses locales de secours. |
| Compte sans rôle (« Ce compte n'a aucun rôle ») | Compte créé hors de l'application : lui attribuer un rôle dans la console Keycloak. |

## 9. État actuel, limites et pistes

### Réalisé

Les 8 microservices + Config Server, Eureka et gateway, Kafka (saga de candidature, outbox/inbox, CQRS), Keycloak,
interface complète des trois espaces branchée sur l'API, assistant Gemini (candidat et recruteur), analyse réelle du CV,
e-mails de changement de statut, résilience (Feign, gateway), vérification de propriétaire, pagination serveur, aperçu du
CV sans téléchargement, gestion des événements par l'administrateur.

### Limites connues

- Les ports des microservices sont ouverts en développement : à fermer en production.
- `/api/ia/analyses` n'est pas filtré par recruteur ; les listes de recruteurs et d'administrateurs sont lisibles par tout
  utilisateur connecté (besoin du formulaire de contact).
- Les services Spring n'ont pas de politique de redémarrage automatique : au tout premier démarrage, il peut être
  nécessaire de relancer `docker compose up -d` (voir §8).
- Les inscriptions aux événements ont été retirées (événements informatifs, gérés par l'administrateur).
- Une partie des métadonnées d'analyse du CV est encore conservée dans le navigateur (`localStorage`).
- Pas de tests automatisés d'intégration ; les vérifications ont été faites à la main et par scripts.

### Pistes d'amélioration

Notifier le recruteur à chaque nouvelle candidature, extraire formations/expériences/projets du CV, faire lire le texte
du CV par l'assistant, déploiement Azure, collection Postman, tests automatisés, `restart: on-failure` dans le compose.

## 10. Documentation détaillée

| Fichier | Contenu |
|---|---|
| [`docs/KEYCLOAK.md`](docs/KEYCLOAK.md) | Realm, clients, rôles, comptes, tests avec curl, points à durcir |
| [`docs/FRONTEND.md`](docs/FRONTEND.md) | Organisation du frontend, branchement à l'API |
| [`docs/EDA.md`](docs/EDA.md) | Architecture événementielle : topics, saga, outbox/inbox, CQRS |
| [`docs/RESILIENCE.md`](docs/RESILIENCE.md) | Retry, circuit breaker, bulkhead, cache sur les appels Feign et Gemini |
| [`docs/PROPRIETE-PAGINATION-GATEWAY.md`](docs/PROPRIETE-PAGINATION-GATEWAY.md) | Propriété des données, pagination, résilience de la gateway |
