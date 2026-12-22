import { del, get, lireImage, patch, post, put, qs, televerser, telechargerFichier } from './client';

/** Un point d'accès par ressource. Les chemins sont ceux exposés par la gateway. */
const comptes = (base) => ({
  lister: () => get(base),
  creer: (corps) => post(base, corps),
  modifier: (id, corps) => put(`${base}/${id}`, corps),
  activer: (id) => patch(`${base}/${id}/activer`),
  desactiver: (id) => patch(`${base}/${id}/desactiver`),
  supprimer: (id) => del(`${base}/${id}`),
});

export const candidats = {
  ...comptes('/api/candidats'),
  definirCv: (id, cvId) => put(`/api/candidats/${id}/cv`, { cvId }),
};

export const recruteurs = comptes('/api/recruteurs');
export const administrateurs = comptes('/api/admin/administrateurs');
/** Profil de l'utilisateur connecté (relié à son compte Keycloak par la gateway). */
export const moiDe = (role) => get(({ candidat: '/api/candidats', recruteur: '/api/recruteurs', admin: '/api/admin/administrateurs' })[role] + '/moi');

/** Comptes d'authentification Keycloak (administrateurs uniquement). */
export const comptesKeycloak = {
  creer: (corps) => post('/api/admin/comptes', corps),
  activation: (keycloakId, actif) => patch(`/api/admin/comptes/${keycloakId}/activation${qs({ actif })}`),
  supprimer: (keycloakId) => del(`/api/admin/comptes/${keycloakId}`),
  roleInitial: () => post('/api/admin/comptes/moi/role-initial'),
  /** Aligne e-mail et nom du compte Keycloak sur le profil (soi-même : « moi », sinon un administrateur). */
  identite: (keycloakId, corps) => put(`/api/admin/comptes/${keycloakId ?? 'moi'}/identite`, corps),
};

/** Assistant conversationnel (Gemini via ia-service). */
export const assistantIa = {
  poser: (corps) => post('/api/ia/assistant', corps),
};

export const comptesDe = (role) => ({ candidat: candidats, recruteur: recruteurs, admin: administrateurs })[role];

export const offres = {
  lister: () => get('/api/offres'),
  creer: (corps) => post('/api/offres', corps),
  modifier: (id, corps) => put(`/api/offres/${id}`, corps),
  publier: (id) => patch(`/api/offres/${id}/publier`),
  archiver: (id) => patch(`/api/offres/${id}/archiver`),
  supprimer: (id) => del(`/api/offres/${id}`),
};

export const evenements = {
  lister: () => get('/api/evenements'),
  creer: (corps) => post('/api/evenements', corps),
  modifier: (id, corps) => put(`/api/evenements/${id}`, corps),
  supprimer: (id) => del(`/api/evenements/${id}`),
};

export const candidatures = {
  /** Lecture CQRS : vue enrichie (offre, score) servie par candidat-service. */
  vue: (filtres) => get(`/api/candidatures/vue${qs(filtres)}`),
  postuler: (corps, idempotencyKey) => post('/api/candidatures', corps, { idempotencyKey }),
  changerStatut: (id, corps) => patch(`/api/candidatures/${id}/statut`, corps),
  annuler: (id) => post(`/api/candidatures/${id}/annulation`),
};

export const analyses = { lister: () => get('/api/ia/analyses') };

export const notifications = {
  lister: (destinataireId) => get(`/api/notifications${qs({ destinataireId })}`),
  creer: (corps) => post('/api/notifications', corps),
  lue: (id) => patch(`/api/notifications/${id}/lue`),
  toutesLues: (destinataireId) => patch(`/api/notifications/lues${qs({ destinataireId })}`),
};

export const fichiers = {
  lesCv: () => get('/api/fichiers?type=CV'),
  televerserCv: (fichier) => televerser('/api/fichiers', fichier, 'CV'),
  telecharger: (id, nom) => telechargerFichier(`/api/fichiers/${id}/contenu`, nom),
  televerserPhoto: (fichier) => televerser('/api/fichiers', fichier, 'PHOTO'),
  /** PDF d'un CV pour l'afficher dans la page, sans le télécharger : renvoie une adresse locale (blob:). */
  apercu: (id) => lireImage(`/api/fichiers/${id}/contenu`),
  photo: (keycloakId) => lireImage(`/api/fichiers/photo/${encodeURIComponent(keycloakId)}`),
};
