import Keycloak from 'keycloak-js';

/**
 * Authentification Keycloak (OpenID Connect, Authorization Code + PKCE).
 * Le realm « recrutement » et le client « recrutement-frontend » sont créés par docker/keycloak/recrutement-realm.json.
 */
const configuration = {
  url: import.meta.env.VITE_KEYCLOAK_URL ?? 'http://localhost:8080',
  realm: import.meta.env.VITE_KEYCLOAK_REALM ?? 'recrutement',
  clientId: import.meta.env.VITE_KEYCLOAK_CLIENT ?? 'recrutement-frontend',
};
let kc = new Keycloak(configuration);
let indisponible = false;

let demarrage = null;

/**
 * À appeler une fois au démarrage : détecte une session existante (SSO) sans page de connexion.
 * Ne bloque et n'échoue jamais : si Keycloak est lent ou arrêté, l'application démarre en mode anonyme
 * (offres et événements restent consultables) et `keycloakIndisponible()` renvoie true.
 */
export function demarrer() {
  demarrage ??= (async () => {
    try {
      await kc.init({
        onLoad: 'check-sso',
        pkceMethod: 'S256',
        checkLoginIframe: false,
        messageReceiveTimeout: 4000,
        silentCheckSsoRedirectUri: `${window.location.origin}/silent-check-sso.html`,
      });
    } catch (e) {
      console.warn('Vérification silencieuse de session Keycloak échouée, démarrage anonyme', e);
      // Une instance ne peut être initialisée qu'une fois : on repart d'une instance neuve, sans vérification réseau.
      kc = new Keycloak(configuration);
      try {
        await kc.init({ pkceMethod: 'S256', checkLoginIframe: false });
      } catch (e2) {
        console.warn('Keycloak injoignable', e2);
      }
      indisponible = true;
    }
    return kc.authenticated;
  })();
  return demarrage;
}

/** Vrai si Keycloak n'a pas répondu au démarrage (la navigation publique reste possible). */
export const keycloakIndisponible = () => indisponible;

/** Force l'émission d'un nouveau jeton (pour prendre en compte un rôle qui vient d'être attribué). */
export async function renouvelerJeton() {
  await kc.updateToken(-1);
}

export const estConnecte = () => Boolean(kc.authenticated);

/** Rôle principal côté application : administrateur > recruteur > candidat. */
export function roleApplication() {
  const roles = kc.tokenParsed?.realm_access?.roles ?? [];
  if (roles.includes('administrateur')) return 'admin';
  if (roles.includes('recruteur')) return 'recruteur';
  if (roles.includes('candidat')) return 'candidat';
  return null;
}

export const identite = () => ({
  id: kc.tokenParsed?.sub,
  email: kc.tokenParsed?.email,
  prenom: kc.tokenParsed?.given_name,
  nom: kc.tokenParsed?.family_name,
});

/** Jeton valide (renouvelé s'il expire dans moins de 30 s), ou null si personne n'est connecté. */
export async function jeton() {
  if (!kc.authenticated) return null;
  try {
    await kc.updateToken(30);
  } catch {
    kc.login({ locale: 'fr' });
    return null;
  }
  return kc.token;
}

const adresse = (chemin) => `${window.location.origin}${chemin || '/'}`;
export const connexion = (retour) => kc.login({ redirectUri: adresse(retour), locale: 'fr' });
export const inscription = () => kc.register({ redirectUri: adresse('/'), locale: 'fr' });
export const deconnexion = (retour) => kc.logout({ redirectUri: adresse(typeof retour === 'string' ? retour : '/') });
/** Page Keycloak de gestion du compte (mot de passe, e-mail). */
export const gererCompte = () => kc.accountManagement();
