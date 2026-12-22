import { extraireCompetences } from '../lib/analyse';
import { isoJour, isoMaintenant } from '../lib/format';
import { competencesUniques, memeCompetence } from '../lib/competences';

/** Conversion entre les objets du backend et ceux utilisés par les pages. */

// --- Libellés --------------------------------------------------------------
export const CONTRAT_LABEL = { STAGE_PFE: 'Stage PFE', STAGE: 'Stage', CDI: 'CDI', CDD: 'CDD' };
export const CONTRAT_CODE = Object.fromEntries(Object.entries(CONTRAT_LABEL).map(([k, v]) => [v, k]));

export const STATUT_OFFRE_LABEL = { BROUILLON: 'Brouillon', PUBLIEE: 'Publiée', ARCHIVEE: 'Archivée' };

export const STATUT_LABEL = {
  EN_ATTENTE_OFFRE: 'En attente',
  SOUMISE: 'Soumise',
  EN_ANALYSE: 'En analyse',
  EN_EVALUATION: 'En évaluation',
  PRESELECTIONNEE: 'Présélectionnée',
  ACCEPTEE: 'Acceptée',
  REFUSEE: 'Refusée',
  ANNULEE: 'Annulée',
};
export const STATUT_CODE = Object.fromEntries(Object.entries(STATUT_LABEL).map(([k, v]) => [v, k]));

const EVENEMENT_LABEL = { FORUM: 'Forum', JOB_DATING: 'Job Dating', WEBINAIRE: 'Webinaire' };
const NOTIF_TYPE = {
  CONFIRMATION: 'confirmation', STATUT: 'statut', CANDIDATURE: 'candidature',
  COMPTE: 'compte', EVENEMENT: 'evenement', SYSTEME: 'message',
};

/** Instant ISO (UTC) -> « 2026-12-01T14:20 » à l'heure locale du navigateur. */
export const versLocal = (instant) => (instant ? isoMaintenant(new Date(instant)) : null);

// --- Offres -------------------------------------------------------------------
export function offre(o) {
  const exigences = o.exigences ?? [];
  return {
    id: o.id,
    recruteurId: o.recruteurId,
    titre: o.titre,
    entreprise: o.entreprise,
    ville: o.ville,
    contrat: CONTRAT_LABEL[o.typeContrat] ?? o.typeContrat,
    domaine: o.domaine,
    duree: o.duree ?? '',
    niveau: o.niveauEtude ?? '',
    description: o.description ?? '',
    publication: o.datePublication ?? null,
    limite: o.dateLimite ?? null,
    statut: STATUT_OFFRE_LABEL[o.statut] ?? o.statut,
    competences: competencesUniques(exigences.filter((e) => e.type === 'COMPETENCE').map((e) => e.libelle)),
    responsabilites: exigences.filter((e) => e.type === 'RESPONSABILITE').map((e) => e.libelle),
    assignes: [o.recruteurId],
  };
}

/** Données du formulaire d'offre -> corps de POST / PUT. */
export const offreVersRequete = (d) => ({
  titre: d.titre,
  entreprise: d.entreprise,
  ville: d.ville,
  typeContrat: CONTRAT_CODE[d.contrat] ?? d.contrat,
  domaine: d.domaine,
  duree: d.duree || null,
  niveauEtude: d.niveau || null,
  description: d.description || null,
  dateLimite: d.limite || null,
  exigences: [
    ...(d.competences ?? []).map((libelle) => ({ type: 'COMPETENCE', libelle })),
    ...(d.responsabilites ?? []).map((libelle) => ({ type: 'RESPONSABILITE', libelle })),
  ],
});

// --- Événements --------------------------------------------------------------------
export const evenement = (e) => ({
  id: e.id,
  titre: e.titre,
  organisateur: e.organisateur,
  type: EVENEMENT_LABEL[e.type] ?? e.type,
  typeCode: e.type,
  date: (e.dateEvenement ?? '').slice(0, 16),
  lieu: e.enLigne ? 'En ligne' : e.lieu,
  lieuSaisi: e.lieu ?? '',
  enLigne: Boolean(e.enLigne),
  description: e.description ?? '',
});

export const evenementVersRequete = (d) => ({
  titre: d.titre,
  organisateur: d.organisateur,
  type: d.typeCode,
  dateEvenement: d.date.length === 16 ? `${d.date}:00` : d.date,
  lieu: d.enLigne && !d.lieuSaisi ? 'En ligne' : d.lieuSaisi,
  enLigne: Boolean(d.enLigne),
  description: d.description || null,
});

export const TYPES_EVENEMENT = Object.entries(EVENEMENT_LABEL);

// --- Comptes -----------------------------------------------------------------------
export const utilisateur = (c, role) => ({
  id: c.id,
  keycloakId: c.keycloakId,
  role,
  prenom: c.prenom,
  nom: c.nom,
  email: c.email,
  telephone: c.telephone ?? '',
  actif: c.actif,
  entreprise: c.entreprise ?? undefined,
  inscription: c.dateInscription ?? null,
});

// --- Profil candidat -----------------------------------------------------------------
export function profil(c, fichiersCv, metaCv) {
  const base = {
    titre: c.titre ?? '',
    disponibilite: c.disponibilite ?? '',
    telephone: c.telephone ?? '',
    ville: c.ville ?? '',
    lien: c.lienProfil ?? '',
    formations: (c.formations ?? []).map((f) => ({ titre: f.titre, periode: f.periode ?? '', lieu: f.lieu ?? '' })),
    experiences: (c.experiences ?? []).map((e) => ({
      titre: e.poste, periode: e.periode ?? '', lieu: e.entreprise ?? '', description: e.description ?? '',
    })),
    projets: (c.projets ?? []).map((p) => ({ titre: p.titre, description: p.description ?? '' })),
    competences: c.competences ?? [],
    preferences: { statuts: c.notifStatuts, recommandations: c.notifRecommandations },
    cv: null,
  };
  const f = c.cvId ? fichiersCv.find((x) => x.id === c.cvId) : null;
  if (f) {
    const meta = metaCv[f.id] ?? {};
    base.cv = {
      id: f.id,
      nom: f.nomFichier,
      taille: f.taille,
      date: isoJour(new Date(f.dateUpload)),
      etat: meta.etat ?? 'ok',
      competences: meta.competences ?? extraireCompetences(base),
    };
  }
  return base;
}

/** Profil + identité -> corps du PUT /api/candidats/{id}. Les listes sont toujours envoyées en entier. */
export const profilVersRequete = (u, p) => ({
  nom: u.nom,
  prenom: u.prenom,
  email: u.email,
  telephone: p.telephone || null,
  titre: p.titre || null,
  ville: p.ville || null,
  disponibilite: p.disponibilite || null,
  lienProfil: p.lien || null,
  competences: p.competences ?? [],
  formations: (p.formations ?? []).map((f) => ({ titre: f.titre, periode: f.periode || null, lieu: f.lieu || null })),
  experiences: (p.experiences ?? []).map((e) => ({
    poste: e.titre, entreprise: e.lieu || null, periode: e.periode || null, description: e.description || null,
  })),
  projets: (p.projets ?? []).map((x) => ({ titre: x.titre, description: x.description || null })),
  notifStatuts: p.preferences?.statuts ?? true,
  notifRecommandations: p.preferences?.recommandations ?? true,
});

// --- Candidatures ---------------------------------------------------------------------
const meme = memeCompetence;

/** Analyse IA : score (vue CQRS) + résultat d'ia-service. Null tant que le résultat n'est pas arrivé. */
function analyseDe(vue, analyses, offreDeLaCandidature) {
  const terminee = analyses.find((a) => a.candidatureId === vue.id && a.statut === 'TERMINEE');
  const score = vue.analyseScore ?? terminee?.score;
  if (score == null) return null;
  const extraites = terminee?.competences ?? [];
  const exigees = offreDeLaCandidature?.competences ?? [];
  const correspondantes = exigees.filter((c) => extraites.some((x) => meme(x, c)));
  return {
    score: Math.round(score),
    resume: terminee?.justification ?? null,
    correspondantes,
    manquantes: exigees.filter((c) => !correspondantes.includes(c)),
  };
}

export function candidature(vue, { analyses, offres, fichiersCv }) {
  const fichier = vue.cvId ? fichiersCv.find((f) => f.id === vue.cvId) : null;
  return {
    id: vue.id,
    candidatId: vue.candidatId,
    offreId: vue.offreId,
    date: versLocal(vue.dateCandidature),
    cv: fichier?.nomFichier ?? (vue.cvId ? 'CV.pdf' : 'Aucun CV'),
    cvId: vue.cvId,
    message: vue.message ?? '',
    statut: STATUT_LABEL[vue.statut] ?? vue.statut,
    analyse: analyseDe(vue, analyses, offres.find((o) => o.id === vue.offreId)),
    // Le backend renvoie l'historique du plus ancien au plus récent ; les pages l'affichent à l'envers.
    historique: [...(vue.historique ?? [])].reverse().map((h) => ({
      statut: STATUT_LABEL[h.statut] ?? h.statut, date: versLocal(h.date), note: h.note ?? undefined,
    })),
  };
}

// --- Notifications ----------------------------------------------------------------------
export const notification = (n, userId) => ({
  id: n.id,
  userId,
  type: NOTIF_TYPE[n.type] ?? 'message',
  titre: n.titre,
  texte: n.texte,
  date: versLocal(n.dateCreation),
  lue: n.lue,
});
