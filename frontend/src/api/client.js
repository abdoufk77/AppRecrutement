/**
 * Client HTTP vers la passerelle (gateway). Les chemins commencent par /api/...
 * - En développement (npm run dev) : le proxy de vite.config.js renvoie /api vers http://localhost:8889.
 * - En production (Docker) : nginx renvoie /api vers le conteneur gateway.
 * VITE_API_URL permet de viser une autre adresse (ex. http://localhost:8889) sans proxy.
 */
import { jeton } from '../auth/keycloak';

const BASE = import.meta.env.VITE_API_URL ?? '';

export class ApiError extends Error {
  constructor(message, status = 0, details = null) {
    super(message);
    this.name = 'ApiError';
    this.status = status;
    this.details = details;
  }
}

async function requete(chemin, { methode = 'GET', corps, entetes = {}, formulaire } = {}) {
  const options = { method: methode, headers: { Accept: 'application/json', ...entetes } };
  if (formulaire) {
    options.body = formulaire; // multipart : le navigateur fixe lui-même le Content-Type
  } else if (corps !== undefined) {
    options.headers['Content-Type'] = 'application/json';
    options.body = JSON.stringify(corps);
  }
  const t = await jeton();
  if (t) options.headers.Authorization = `Bearer ${t}`;
  let reponse;
  try {
    reponse = await fetch(`${BASE}${chemin}`, options);
  } catch {
    throw new ApiError('Serveur injoignable. Vérifiez que le backend est démarré.');
  }
  if (reponse.status === 204) return null;
  let json = (reponse.headers.get('content-type') ?? '').includes('json') ? await reponse.json().catch(() => null) : null;
  if (reponse.ok && methode === 'GET' && Array.isArray(json)) {
    json = await suivrePages(chemin, entetes, t, reponse, json);
  }
  if (!reponse.ok) {
    const message = json?.detail || json?.message || json?.title
      || (reponse.status === 401 ? 'Session expirée : reconnectez-vous.'
        : reponse.status === 403 ? "Vous n'avez pas le droit d'effectuer cette action."
        : reponse.status === 503 ? 'Service momentanément indisponible.' : `Erreur ${reponse.status}`);
    throw new ApiError(message, reponse.status, json);
  }
  return json;
}

/**
 * Les listes sont paginées par le serveur (en-têtes X-Total-Count / X-Page-Size). Tant que le total n'est pas atteint,
 * les pages suivantes sont demandées ; au plus 25 pages par appel pour borner la charge.
 */
async function suivrePages(chemin, entetes, t, premiere, debut) {
  const total = Number(premiere.headers.get('X-Total-Count'));
  const taille = Number(premiere.headers.get('X-Page-Size'));
  if (!total || !taille || chemin.includes('page=') || debut.length >= total) return debut;
  const tout = [...debut];
  for (let page = 1; tout.length < total && page < 25; page += 1) {
    const url = `${BASE}${chemin}${chemin.includes('?') ? '&' : '?'}page=${page}&taille=${taille}`;
    const options = { headers: { Accept: 'application/json', ...entetes } };
    if (t) options.headers.Authorization = `Bearer ${t}`;
    const suite = await fetch(url, options).catch(() => null);
    if (!suite?.ok) break;
    const lot = await suite.json().catch(() => null);
    if (!Array.isArray(lot) || lot.length === 0) break;
    tout.push(...lot);
  }
  return tout;
}

export const qs = (params = {}) => {
  const q = new URLSearchParams(Object.entries(params).filter(([, v]) => v !== undefined && v !== null && v !== ''));
  return q.size ? `?${q}` : '';
};

export const get = (chemin) => requete(chemin);
export const post = (chemin, corps, entetes) => requete(chemin, { methode: 'POST', corps, entetes });
export const put = (chemin, corps) => requete(chemin, { methode: 'PUT', corps });
export const patch = (chemin, corps) => requete(chemin, { methode: 'PATCH', corps });
export const del = (chemin) => requete(chemin, { methode: 'DELETE' });

export function televerser(chemin, fichier, type) {
  const formulaire = new FormData();
  formulaire.append('fichier', fichier);
  formulaire.append('type', type);
  return requete(chemin, { methode: 'POST', formulaire });
}

/** Récupère une image protégée et renvoie une adresse locale (blob:) affichable dans <img> ; null si elle n'existe pas. */
export async function lireImage(chemin) {
  const t = await jeton();
  const reponse = await fetch(`${BASE}${chemin}`, { headers: t ? { Authorization: `Bearer ${t}` } : {} }).catch(() => null);
  if (!reponse?.ok) return null;
  return URL.createObjectURL(await reponse.blob());
}

/** Télécharge un fichier protégé (le jeton ne peut pas passer par un simple lien). */
export async function telechargerFichier(chemin, nom) {
  const t = await jeton();
  const reponse = await fetch(`${BASE}${chemin}`, { headers: t ? { Authorization: `Bearer ${t}` } : {} });
  if (!reponse.ok) throw new ApiError(`Téléchargement impossible (${reponse.status}).`, reponse.status);
  const url = URL.createObjectURL(await reponse.blob());
  const lien = document.createElement('a');
  lien.href = url;
  lien.download = nom ?? 'fichier';
  lien.click();
  setTimeout(() => URL.revokeObjectURL(url), 10000);
}
