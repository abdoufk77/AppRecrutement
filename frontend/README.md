# RecruitAI — interface React

Les 28 écrans des maquettes, plus les pages À propos et Contact, réunis dans une seule application : React, Vite, React Router, Tailwind CSS, Lucide.

## Lancer le projet

Node.js 20.19 ou plus récent est nécessaire.

```bash
npm install
npm run dev
```

Ouvrez ensuite http://localhost:5173. Pour la mise en production : `npm run build` (résultat dans `dist/`). Le serveur doit renvoyer `index.html` pour toutes les adresses.

## Comptes de démonstration

Boutons d'accès direct sur la page de connexion (onglets Candidat et Recruteur), ou par e-mail avec n'importe quel mot de passe :

| Rôle | E-mail |
| --- | --- |
| Candidat | salma.bennani@etu.um5.ac.ma |
| Recruteur | nadia.benali@atlastech.ma |
| Administrateur | karim.idrissi@recruitai.ma |

## Organisation

```
src/
  components/   ui.jsx (boutons, champs, tableau, modales…), mises en page, offres, CV, chat
  context/      StoreContext.jsx : données et actions de l'application
  data/         seed.js : données de départ ; constantes.js : statuts, villes, rôles
  lib/          dates, analyse de CV, assistants, PDF
  pages/        public/, candidat/, recruteur/, admin/, commun/
```

## Ce qui est simulé

Il n'y a pas de serveur : les données sont enregistrées dans le navigateur (localStorage).

| Fonction | À remplacer dans |
| --- | --- |
| Connexion et mots de passe (Keycloak) | `pages/public/Connexion.jsx`, `Inscription.jsx`, `pages/commun/Parametres.jsx` |
| Lecture et écriture des données | `context/StoreContext.jsx` |
| Analyse du CV et score | `lib/analyse.js` |
| Réponses des assistants IA | `lib/assistant.js` |
| Stockage des PDF (MinIO) | `lib/cv.js` |
| Coordonnées et envoi du formulaire de contact | `data/constantes.js` (`CONTACT`), `envoyerMessage` dans `context/StoreContext.jsx` |
| E-mail de réinitialisation | `pages/public/MotDePasseOublie.jsx` |

Les contrôles de rôle côté navigateur ne protègent pas les données : le serveur devra aussi les vérifier.
