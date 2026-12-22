/**
 * Comparaison tolérante de compétences : « Spring Boot », « SpringBoot », « spring-boot » ou « Spring Boot 3 »
 * désignent la même compétence. Insensible à la casse, aux accents, aux espaces et à la ponctuation courante,
 * ainsi qu'à un numéro de version final. « Java » et « JavaScript » restent distincts (pas de recherche partielle).
 */
export function cleCompetence(texte) {
  const base = String(texte ?? '')
    .normalize('NFD').replace(/[\u0300-\u036f]/g, '')
    .toLowerCase()
    .replace(/[\s\-_.\/]+/g, '');
  const sansVersion = base.replace(/\d+$/, '');
  return sansVersion || base;
}

export const memeCompetence = (a, b) => cleCompetence(a) === cleCompetence(b);

/**
 * Une exigence peut regrouper plusieurs compétences (« Java / Spring Boot », « React, Node.js »).
 * On les sépare pour filtrer et comparer chacune, et on retire les doublons (même clé tolérante).
 */
export function competencesUniques(libelles = []) {
  const vues = new Map();
  libelles
    .flatMap((l) => String(l ?? '').split(/\s*(?:\/|,|;|\+|\bet\b|&)\s*/i))
    .map((l) => l.trim())
    .filter(Boolean)
    .forEach((l) => { if (!vues.has(cleCompetence(l))) vues.set(cleCompetence(l), l); });
  return [...vues.values()];
}
