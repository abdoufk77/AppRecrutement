# Liaison frontend ↔ backend

Le frontend appelle uniquement `/api/...` (même origine) :
- **Docker** : nginx (port 3000) renvoie `/api/` vers `gateway:8889`.
- **Développement** (`npm run dev`) : le proxy Vite renvoie `/api` vers `http://localhost:8889`.

## Lancer
1. `docker compose up -d --build` (attendre que `gateway` soit up)
2. `node frontend/scripts/seed-demo.mjs` (données de démo, idempotent)
3. http://localhost:3000 → « Se connecter » (page Keycloak, mot de passe `Passw0rd!`) avec :
   - `salma.bennani@etu.um5.ac.ma` (candidat)
   - `nadia.benali@atlastech.ma` (recruteur)
   - `karim.idrissi@recruitai.ma` (administrateur)

## Limites actuelles
- Authentification : voir `docs/KEYCLOAK.md`.
- Changement de rôle d'un compte non pris en charge (créer un nouveau compte).
- Le formulaire de contact exige d'être connecté (notification aux administrateurs).
- Inscriptions aux événements, photo de profil, extraction des compétences du CV importé et assistant : restent locaux au navigateur.
- Une offre a un seul recruteur.
- Une candidature passe par « En attente » puis « Soumise » (saga asynchrone, rafraîchissement toutes les 6 s).
- Le score d'analyse vient de `PUT /api/ia/analyses/{id}/resultat` (le script de démo joue le moteur IA).
