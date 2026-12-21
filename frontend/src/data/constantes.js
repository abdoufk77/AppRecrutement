export const VILLES = ['Casablanca', 'Rabat', 'Tanger', 'Marrakech', 'Fès'];
export const CONTRATS = ['Stage PFE', 'Stage', 'CDI', 'CDD'];
export const DOMAINES = ['Développement logiciel', 'Data & IA', 'Cloud & DevOps', 'Cybersécurité'];
export const NIVEAUX = ['Bac +5 (Ingénieur / Master)', 'Bac +3 (Licence)', 'Bac +2 (DUT / BTS)'];
export const STATUTS = ['Soumise', 'En analyse', 'En évaluation', 'Présélectionnée', 'Acceptée', 'Refusée'];
export const EN_ATTENTE = ['Soumise', 'En analyse', 'En évaluation'];
export const ROLES = { candidat: 'Candidat', recruteur: 'Recruteur', admin: 'Administrateur' };
export const ACCUEIL_ROLE = { candidat: '/candidat', recruteur: '/recruteur', admin: '/admin' };

/** Coordonnées affichées sur la page Contact : à remplacer par les vôtres. */
export const CONTACT = {
  email: 'contact@recruitai.example',
  telephone: '+212 5 00 00 00 00',
  adresse: 'Adresse à compléter, Maroc',
};

/** Couleur (ton) associée à chaque libellé de badge. */
export const TONS = {
  'En attente': 'neutre',
  Annulée: 'erreur',
  Soumise: 'neutre',
  'En analyse': 'info',
  'En évaluation': 'alerte',
  Présélectionnée: 'primaire',
  Acceptée: 'succes',
  Refusée: 'erreur',
  Publiée: 'succes',
  Brouillon: 'alerte',
  Archivée: 'neutre',
  'Stage PFE': 'primaire',
  Stage: 'info',
  CDI: 'succes',
  CDD: 'alerte',
  Actif: 'succes',
  Désactivé: 'neutre',
  Candidat: 'primaire',
  'Recruteur': 'info',
  Administrateur: 'neutre',
  Forum: 'primaire',
  'Job Dating': 'info',
  Webinaire: 'neutre',
};

export const NOTES_STATUT = {
  'En attente': "Validation de l'offre en cours.",
  Annulée: 'Candidature annulée.',
  Soumise: 'Candidature enregistrée sur la plateforme.',
  'En analyse': 'Extraction automatique des compétences et vérification du CV.',
  'En évaluation': "Dossier en cours d'examen par l'équipe technique.",
  Présélectionnée: 'Votre profil a été présélectionné par l’équipe de recrutement pour un entretien technique.',
  Acceptée: 'Votre candidature a été acceptée.',
  Refusée: "Votre candidature n'a pas été retenue pour cette offre.",
};
