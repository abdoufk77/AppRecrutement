# Propriété des données, pagination et résilience de la gateway

## 1. Vérification de propriétaire

Le gateway valide le jeton Keycloak et transmet `X-Via-Gateway`, `X-User-Id` (= sub Keycloak) et `X-User-Roles`
(en supprimant ceux envoyés par le client). Chaque service lit ces en-têtes (`security/Acces`) :

| Appel | Traitement |
|---|---|
| sans `X-Via-Gateway` (OpenFeign, tâches internes) | confiance : aucune restriction |
| `X-Via-Gateway` sans `X-User-Id` | visiteur anonyme |
| `X-User-Id` + rôles | utilisateur ; l'administrateur n'a aucune restriction de propriété |

Règles appliquées :

- **offre-service** : création seulement pour son propre profil recruteur ; modifier / publier / archiver / supprimer
  seulement ses offres (403 sinon) ; visiteurs et candidats ne voient que les offres PUBLIEES (une offre non publiée
  d'un autre renvoie 404) ; un recruteur voit les publiées + les siennes.
- **candidat-service** : on ne postule qu'avec son propre profil ; un candidat ne lit que ses candidatures ; un
  recruteur ne lit que celles de ses offres ; seul le recruteur de l'offre change le statut ; seul le candidat retire
  sa candidature ; un profil candidat n'est modifiable que par lui (lisible par les recruteurs).
- **recruteur-service** : modifier / (dés)activer / supprimer seulement son propre profil.
- **notification-service** : liste, compteur, lecture, suppression limités au destinataire (`destinataireId` = id Keycloak).
- **stockage-service** : colonne `proprietaire` renseignée à l'upload ; lecture par le propriétaire, un administrateur,
  ou un recruteur (CV) ; suppression par le propriétaire ; liste limitée à ses fichiers (recruteur : tous les CV).
  Les fichiers antérieurs (propriétaire nul) restent lisibles.

Limites connues : `GET /api/ia/analyses` n'est pas filtré par recruteur ; les ports des microservices doivent rester
fermés en production (seul le gateway est exposé), sinon les en-têtes pourraient être forgés.

## 2. Pagination côté serveur

Listes paginées : offres, candidatures (+ vue), candidats, recruteurs, fichiers. Paramètres `page` (0, 1, …) et `taille`
(100 par défaut, 200 maximum). Le corps reste un tableau ; le total est dans `X-Total-Count` (+ `X-Total-Pages`,
`X-Page`, `X-Page-Size`). Le client frontend (`api/client.js`) suit automatiquement les pages suivantes
(25 pages au plus par appel) : les écrans existants n'ont rien à changer.

## 3. Résilience du gateway

Configurée dans `config-repo/gateway.properties` + `gateway/resilience` :

- **Circuit breaker** par route (fenêtre de 10 appels, ouverture à 50 % d'échecs, 15 s d'attente, délai 60 s),
  repli `503` JSON (`/fallback/indisponible`).
- **Retry** sur les requêtes GET (2 nouvelles tentatives, attente 100-500 ms) en cas de 502/503/504.
- **Limitation de débit** en mémoire (`LimitationDebitFilter`) : 300 requêtes / 10 s par utilisateur (ou IP) et
  20 requêtes / minute sur `/api/ia/`, réponse 429 + `Retry-After`. Propriétés `gateway.limite.*`.
- Délais de connexion 3 s / réponse 60 s.

## 4. Données déplacées dans la base

- **Inscriptions aux événements** : fonctionnalité retirée (les événements sont informatifs). Création, modification et
  suppression des événements réservées à l'administrateur (page « Événements » de l'espace admin).
- **Photo de profil** : fichier de type `PHOTO` (une seule par utilisateur), lue via `GET /api/fichiers/photo/{keycloakId}`.
- **Date d'inscription** : colonne `date_inscription` sur candidat, recruteur, administrateur (null pour les profils
  créés avant ; `seed-demo.sql` la renseigne pour les comptes de démo).
- **E-mail** : le changement d'e-mail / nom met aussi à jour Keycloak (`PUT /api/admin/comptes/moi/identite`, ou
  `/{keycloakId}/identite` pour un administrateur) avant d'enregistrer le profil ; un e-mail déjà pris est refusé.
