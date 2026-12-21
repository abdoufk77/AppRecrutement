/**
 * Calcul du score de correspondance CV / offre.
 * Simulation locale, sans modèle d'IA : 60 pts compétences, 20 pts formation, 20 pts expérience.
 * À remplacer par un appel à votre service d'analyse.
 */
import { memeCompetence } from './competences';

export const competencesDe = (profil) => [
  ...new Set([...(profil.competences ?? []), ...(profil.cv?.competences ?? [])]),
];

export const exigencesDe = (offre) => [...offre.competences, ...(offre.competencesBonus ?? [])];

export function analyser(profil, offre) {
  const acquises = competencesDe(profil);
  const exigences = exigencesDe(offre);
  const correspondantes = exigences.filter((c) => acquises.some((a) => memeCompetence(a, c)));
  const manquantes = exigences.filter((c) => !correspondantes.includes(c));
  const technique = exigences.length
    ? Math.round((60 * correspondantes.length) / exigences.length)
    : 60;
  const formation = profil.formations.length ? 20 : 0;
  const experience = Math.min(20, 7 * (profil.experiences.length + profil.projets.length));
  return {
    score: technique + formation + experience,
    technique,
    formation,
    experience,
    correspondantes,
    manquantes,
  };
}

export const adequation = (score) =>
  score >= 75 ? 'Forte adéquation' : score >= 50 ? 'Adéquation moyenne' : 'Adéquation faible';

/** Compétences retournées après l'import d'un CV (simulation de l'extraction). */
export const extraireCompetences = (profil) =>
  profil.competences.length
    ? [...new Set([...profil.competences, 'REST API', 'Git'])]
    : ['JavaScript', 'React', 'SQL', 'Git'];
