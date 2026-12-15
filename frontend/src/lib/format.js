// Les dates sont stockées en ISO local : « 2026-12-01 » ou « 2026-12-01T14:20 ».
const deux = (n) => String(n).padStart(2, '0');

export const isoJour = (d = new Date()) =>
  `${d.getFullYear()}-${deux(d.getMonth() + 1)}-${deux(d.getDate())}`;

export const isoMaintenant = (d = new Date()) =>
  `${isoJour(d)}T${deux(d.getHours())}:${deux(d.getMinutes())}`;

export function ajouterJours(iso, jours) {
  const [jour, heure] = iso.split('T');
  const [a, m, j] = jour.split('-').map(Number);
  const resultat = isoJour(new Date(a, m - 1, j + jours));
  return heure ? `${resultat}T${heure}` : resultat;
}

export function formatDate(iso) {
  if (!iso) return '—';
  const [a, m, j] = iso.slice(0, 10).split('-');
  return `${j}/${m}/${a}`;
}

export const formatHeure = (iso) => iso?.slice(11, 16) ?? '';

export const formatDateHeure = (iso, separateur = ' à ') =>
  formatHeure(iso) ? `${formatDate(iso)}${separateur}${formatHeure(iso)}` : formatDate(iso);

export const formatTaille = (octets) =>
  octets < 1024 * 1024
    ? `${Math.max(1, Math.round(octets / 1024))} Ko`
    : `${(octets / 1024 / 1024).toFixed(1).replace('.', ',')} Mo`;

export const initiales = (u) => `${u.prenom?.[0] ?? ''}${u.nom?.[0] ?? ''}`.toUpperCase();

export const nomComplet = (u) => (u ? `${u.prenom} ${u.nom}` : 'Compte supprimé');

/** Recherche insensible à la casse et aux accents. */
const normaliser = (s) => s.normalize('NFD').replace(/[̀-ͯ]/g, '').toLowerCase();

export function correspond(recherche, ...champs) {
  const texte = normaliser(champs.join(' '));
  return normaliser(recherche).split(/\s+/).every((mot) => texte.includes(mot));
}

export const nouvelId = () => Date.now().toString(36) + Math.random().toString(36).slice(2, 7);
