# Keycloak (authentification et rôles)

## Architecture
```
Navigateur ──(OIDC, code + PKCE)──▶ Keycloak :8080 (realm « recrutement »)
     │ jeton JWT (rôles realm : candidat | recruteur | administrateur)
     ▼
Gateway :8889 ── valide le jeton + règles par rôle ── ajoute X-User-Id / Email / Prenom / Nom / Roles
     ▼
Microservices (réseau interne, sans Spring Security) : « /moi » relie le compte Keycloak au profil métier
```
- **Gateway** (`gateway/.../security/SecurityConfig`) : lecture publique des offres/événements, `/api/admin/**` réservé aux administrateurs, dépôt de candidature réservé aux candidats, statut/offres/IA réservés aux recruteurs et administrateurs, etc. (voir le fichier, une règle par ligne).
- **IdentiteFilter** : supprime les en-têtes `X-User-*` envoyés par le client puis les remplace par ceux du jeton vérifié.
- **Microservices** : pas de JWT à gérer, donc les tests directs (`curl` sur 8081…8087) restent simples. Ils ne doivent pas être exposés à Internet : en production (Azure), seule la gateway l'est.
- **`GET /api/{candidats|recruteurs|admin/administrateurs}/moi`** : retrouve le profil par `sub` Keycloak, sinon par e-mail (et relie le compte). Si aucun profil n'existe, il est **créé automatiquement** à partir du jeton (candidat, recruteur ou administrateur) ; la gateway n'autorise `/moi` que pour le rôle correspondant.
- **Création de comptes par l'administrateur** : `POST /api/admin/comptes` (administration-service, compte de service `recrutement-admin` de Keycloak) crée l'utilisateur avec un mot de passe temporaire et un seul rôle ; le frontend crée ensuite le profil dans le service concerné avec le `keycloakId` obtenu (suppression du compte Keycloak si ce second appel échoue).

## Démarrage
`docker compose up -d --build` démarre Keycloak (http://localhost:8080, console `admin` / `admin`) et importe `docker/keycloak/recrutement-realm.json`.
Puis `node frontend/scripts/seed-demo.mjs` (profils, offres, événements, candidatures).

Comptes de démonstration (mot de passe `Passw0rd!`) : `karim.idrissi@recruitai.ma` (administrateur), `nadia.benali@atlastech.ma`, `h.berrada@marocdigitallab.ma`, `s.alami@finserve.ma` (recruteurs), `salma.bennani@etu.um5.ac.ma`, `youssef.elamrani@etu.inpt.ac.ma`, `kenza.tazi@etu.emi.ac.ma`, `omar.chraibi@etu.ensem.ac.ma` (candidats).
Inscription libre : « Créer un compte » sur la page Keycloak → rôle `candidat`.

## À durcir avant la mise en ligne
- Changer `admin/admin`, le secret `recrutement-admin` (variable `KEYCLOAK_ADMIN_CLIENT_SECRET`), supprimer le client `recrutement-cli` et les utilisateurs de démonstration, passer `start-dev` en `start` avec HTTPS et une vraie base.
- Mettre l'URL publique dans `KC_HOSTNAME`, les redirections du client `recrutement-frontend` et `KEYCLOAK_ISSUER_URI`.
- Les règles de la gateway contrôlent le **rôle**, pas la **propriété** (un candidat pourrait modifier le profil d'un autre en connaissant son identifiant) : à renforcer en comparant `X-User-Id` dans les services.
- Changer l'e-mail d'un compte dans l'application ne le change pas dans Keycloak (champ en lecture seule dans « Paramètres »).

## Tester l'API avec curl / Postman
```bash
TOKEN=$(curl -s http://localhost:8080/realms/recrutement/protocol/openid-connect/token \
  -d grant_type=password -d client_id=recrutement-cli \
  -d username=nadia.benali@atlastech.ma -d 'password=Passw0rd!' | python3 -c 'import sys,json;print(json.load(sys.stdin)["access_token"])')
curl -H "Authorization: Bearer $TOKEN" http://localhost:8889/api/recruteurs/moi
```
Sans jeton : 401. Mauvais rôle : 403. Les services restent testables directement (ports 8081…8087) sans jeton.

## Accès public / connecté
Consultation libre (sans connexion) : accueil, `/offres`, `/offres/:id`, `/evenements`, À propos, Contact. Connexion requise pour postuler, s'inscrire à un événement, et tout espace candidat / recruteur / administrateur (conforme au diagramme de cas d'utilisation : toutes les actions métier incluent « authentification »).
