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
