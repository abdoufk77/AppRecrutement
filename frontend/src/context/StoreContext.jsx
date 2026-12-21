import { createContext, useCallback, useContext, useEffect, useMemo, useRef, useState } from 'react';
import { ApiError } from '../api/client';
import * as M from '../api/mappers';
import * as S from '../api/services';
import * as Auth from '../auth/keycloak';
import { NOTES_STATUT } from '../data/constantes';
import { profilVide } from '../data/seed';
import { extraireCompetences } from '../lib/analyse';
import { estProtege, fichiersCv } from '../lib/cv';
import { isoJour } from '../lib/format';

/**
 * État de l'application. Les données viennent du backend (via la gateway) ; seuls la session et l'état local
 * d'analyse du CV sont gardés dans le navigateur (les inscriptions aux événements et la photo sont côté serveur).
 * Les pages utilisent toujours les mêmes noms (offres, candidatures, postuler…) : seul le corps des actions a changé.
 * Chaque action écrit dans le backend puis recharge les données concernées (aucune mise à jour « optimiste »).
 */
const CLE_CV = 'recruitai:cv';
/** Photos de profil déjà récupérées (identifiant Keycloak -> adresse locale de l'image). */
const photos = new Map();
const DELAI_RAFRAICHISSEMENT = 6000;

const StoreContext = createContext(null);

const lire = (cle, defaut) => {
  try {
    const brut = localStorage.getItem(cle);
    return brut ? JSON.parse(brut) : defaut;
  } catch {
    return defaut;
  }
};
const ecrire = (cle, valeur) => {
  try {
    localStorage.setItem(cle, JSON.stringify(valeur));
  } catch {
    /* stockage plein ou bloqué : l'application fonctionne sans persistance */
  }
};
const uuid = () => globalThis.crypto?.randomUUID?.()
  ?? `${Date.now().toString(16)}-${Math.random().toString(16).slice(2)}`;
const messageDe = (e) => (e instanceof ApiError ? e.message : 'Une erreur inattendue est survenue.');

const ETAT_INITIAL = {
  session: null,
  offres: [],
  utilisateurs: [],
  profils: {},
  candidatures: [],
  notifications: [],
  evenements: [],
  fichiers: [],
  inscriptions: {},
};

/**
 * Offres et événements : publics. Comptes, profils et CV : seulement une fois connecté
 * (la gateway refuse ces lectures aux visiteurs anonymes).
 */
async function chargerPublic() {
  const connecte = Auth.estConnecte();
  const [offres, evenements, candidats, recruteurs, admins, fichiers] = await Promise.all([
    S.offres.lister(), S.evenements.lister(),
    connecte ? S.candidats.lister() : [], connecte ? S.recruteurs.lister() : [],
    connecte ? S.administrateurs.lister() : [], connecte ? S.fichiers.lesCv() : [],
  ]);
  const meta = lire(CLE_CV, {});
  return {
    offres: offres.map(M.offre),
    evenements: evenements.map(M.evenement),
    utilisateurs: [
      ...candidats.map((c) => M.utilisateur(c, 'candidat')),
      ...recruteurs.map((c) => M.utilisateur(c, 'recruteur')),
      ...admins.map((c) => M.utilisateur(c, 'admin')),
    ],
    profils: Object.fromEntries(candidats.map((c) => [c.id, { ...M.profil(c, fichiers, meta), photo: photos.get(c.keycloakId) }])),
    fichiers,
  };
}

/** Candidatures (vue CQRS), résultats d'analyse et notifications de l'utilisateur connecté. */
async function chargerPrive(utilisateur, offres, fichiers) {
  const [vues, analyses, notifs, inscrits] = await Promise.all([
    S.candidatures.vue(utilisateur.role === 'candidat' ? { candidatId: utilisateur.id } : {}),
    S.analyses.lister().catch(() => []),
    S.notifications.lister(utilisateur.keycloakId),
    S.inscriptions.moi().catch(() => null),
  ]);
  return {
    candidatures: vues
      .map((v) => M.candidature(v, { analyses, offres, fichiersCv: fichiers }))
      .sort((a, b) => b.date.localeCompare(a.date)),
    notifications: notifs.map((n) => M.notification(n, utilisateur.id)),
    ...(inscrits ? { inscriptions: { [utilisateur.id]: inscrits } } : {}),
  };
}

export function StoreProvider({ children }) {
  const [db, setDb] = useState(ETAT_INITIAL);
  const [toast, setToast] = useState(null);
  const [chargement, setChargement] = useState({ pret: false, erreur: null });
  const dbRef = useRef(db);
  const file = useRef(Promise.resolve());

  const majDb = useCallback((f) => {
    dbRef.current = typeof f === 'function' ? f(dbRef.current) : f;
    setDb(dbRef.current);
  }, []);

  useEffect(() => {
    if (!toast) return undefined;
    const t = setTimeout(() => setToast(null), 3500);
    return () => clearTimeout(t);
  }, [toast]);

  const utilisateurConnecte = () => {
    const { session, utilisateurs } = dbRef.current;
    return utilisateurs.find((u) => u.id === session && u.actif) ?? null;
  };

  const actions = useMemo(() => {
    const notifier = (texte) => setToast({ id: uuid(), texte });
    const echec = (e) => setToast({ id: uuid(), texte: messageDe(e), erreur: true });
    /** Exécute une écriture : renvoie true si elle a réussi, affiche l'erreur du backend sinon. */
    const executer = async (tache, succes) => {
      try {
        await tache();
        if (succes) notifier(succes);
        return true;
      } catch (e) {
        echec(e);
        return false;
      }
    };
    /** Les écritures partent l'une après l'autre : chacune relit l'état le plus récent. */
    const enfiler = (tache) => {
      const suite = file.current.then(tache);
      file.current = suite.catch(() => {});
      return suite;
    };
    const ecritures = (tache, succes) => enfiler(() => executer(tache, succes));

    const profilActuel = (id) => ({ ...profilVide(), ...dbRef.current.profils[id] });
    const metaCv = (idCv, patch) => {
      const toutes = lire(CLE_CV, {});
      toutes[idCv] = { ...toutes[idCv], ...patch };
      ecrire(CLE_CV, toutes);
    };

    const rafraichirPublic = async () => {
      const donnees = await chargerPublic();
      majDb((s) => ({ ...s, ...donnees }));
    };
    const rafraichirPrive = async () => {
      const u = utilisateurConnecte();
      if (!u) return;
      const donnees = await chargerPrive(u, dbRef.current.offres, dbRef.current.fichiers);
      majDb((s) => ({ ...s, ...donnees }));
    };
    const rafraichirOffres = async () => {
      const offres = (await S.offres.lister()).map(M.offre);
      majDb((s) => ({ ...s, offres }));
    };
    const rafraichirComptes = rafraichirPublic;

    const appliquerCandidat = (c) =>
      majDb((s) => ({
        ...s,
        utilisateurs: s.utilisateurs.map((u) => (u.id === c.id ? M.utilisateur(c, 'candidat') : u)),
        profils: { ...s.profils, [c.id]: { ...M.profil(c, s.fichiers, lire(CLE_CV, {})), photo: photos.get(c.keycloakId) } },
      }));

    return {
      notifier,
      rafraichirPublic,
      rafraichirPrive,

      // Session : portée par Keycloak ; le profil est relié au compte au démarrage (voir `charger`).
      connexion: Auth.connexion,
      inscription: Auth.inscription,
      gererCompte: Auth.gererCompte,
      deconnexion: (retour) => {
        majDb((s) => ({ ...s, session: null, candidatures: [], notifications: [] }));
        Auth.deconnexion(retour);
      },
      reinitialiser: () => rafraichirPublic().catch(echec),

      // Profil et CV
      async majProfil(id, patch) {
        const { cv, photo, ...reste } = patch;
        if (photo !== undefined) {
          const keycloakId = dbRef.current.utilisateurs.find((x) => x.id === id)?.keycloakId;
          // La photo est enregistrée côté serveur (stockage-service) : elle suit le compte d'un appareil à l'autre.
          const ok = await ecritures(async () => {
            const blob = await (await fetch(photo)).blob();
            await S.fichiers.televerserPhoto(new File([blob], 'photo.jpg', { type: blob.type || 'image/jpeg' }));
            if (keycloakId) photos.set(keycloakId, photo);
            majDb((s) => ({ ...s, profils: { ...s.profils, [id]: { ...profilActuel(id), photo } } }));
          });
          if (!ok) return false;
        }
        if (cv) {
          const cible = { ...profilActuel(id).cv, ...cv };
          if (cible.id) metaCv(cible.id, { etat: cible.etat, competences: cible.competences });
          majDb((s) => ({ ...s, profils: { ...s.profils, [id]: { ...profilActuel(id), cv: cible } } }));
        }
        if (!Object.keys(reste).length) return Promise.resolve(true);
        return ecritures(async () => {
          const u = dbRef.current.utilisateurs.find((x) => x.id === id);
          appliquerCandidat(await S.candidats.modifier(id, M.profilVersRequete(u, { ...profilActuel(id), ...reste })));
        });
      },
      importerCv: (candidatId, fichier) =>
        ecritures(async () => {
          const f = await S.fichiers.televerserCv(fichier);
          const c = await S.candidats.definirCv(candidatId, f.id);
          fichiersCv.set(candidatId, fichier);
          metaCv(f.id, { etat: 'analyse', competences: [] });
          majDb((s) => ({ ...s, fichiers: [...s.fichiers.filter((x) => x.id !== f.id), f] }));
          appliquerCandidat(c);
        }),
      // L'extraction des compétences du CV reste une simulation locale ; le score d'une candidature vient d'ia-service.
      terminerAnalyseCv(id, echouee) {
        const cv = profilActuel(id).cv;
        if (!cv) return;
        const suivant = { ...cv, etat: echouee ? 'erreur' : 'ok', competences: echouee ? [] : extraireCompetences(profilActuel(id)) };
        metaCv(cv.id, { etat: suivant.etat, competences: suivant.competences });
        majDb((s) => ({ ...s, profils: { ...s.profils, [id]: { ...profilActuel(id), cv: suivant } } }));
      },

      // Candidatures
      postuler: (candidatId, offreId, { message }) =>
        ecritures(async () => {
          const cvId = profilActuel(candidatId).cv?.id ?? null;
          await S.candidatures.postuler({ candidatId, offreId, cvId, message: message || null }, uuid());
          await rafraichirPrive();
        }),
      changerStatut: (id, statut) =>
        ecritures(async () => {
          await S.candidatures.changerStatut(id, { statut: M.STATUT_CODE[statut], note: NOTES_STATUT[statut] });
          await rafraichirPrive();
        }),
      annulerCandidature: (id) =>
        ecritures(async () => {
          await S.candidatures.annuler(id);
          await rafraichirPrive();
        }, 'Candidature retirée'),
      relancerAnalyse: () => rafraichirPrive().catch(echec),

      // Offres
      creerOffre: (donnees) =>
        ecritures(async () => {
          const o = await S.offres.creer({ recruteurId: dbRef.current.session, ...M.offreVersRequete(donnees) });
          if (donnees.statut === 'Publiée') await S.offres.publier(o.id);
          await rafraichirOffres();
        }),
      modifierOffre: (id, patch) =>
        ecritures(async () => {
          const existante = dbRef.current.offres.find((o) => o.id === id);
          const champs = Object.keys(patch).filter((k) => !['statut', 'publication'].includes(k));
          if (champs.length) await S.offres.modifier(id, M.offreVersRequete({ ...existante, ...patch }));
          if (patch.statut === 'Publiée' && existante.statut !== 'Publiée') await S.offres.publier(id);
          if (patch.statut === 'Archivée' && existante.statut !== 'Archivée') await S.offres.archiver(id);
          await rafraichirOffres();
          if (patch.statut === 'Archivée') await rafraichirPrive();
        }),
      supprimerOffre: (id) =>
        ecritures(async () => {
          await S.offres.supprimer(id);
          await rafraichirOffres();
        }),

      // Comptes (administration)
      // Le compte Keycloak est créé d'abord (mot de passe temporaire), puis le profil métier avec son identifiant.
      ajouterUtilisateur: ({ prenom, nom, email, role, motDePasse, entreprise }) =>
        ecritures(async () => {
          const roleKeycloak = role === 'admin' ? 'administrateur' : role;
          const { keycloakId } = await S.comptesKeycloak.creer({ role: roleKeycloak, prenom, nom, email, motDePasseTemporaire: motDePasse });
          try {
            await S.comptesDe(role).creer({ keycloakId, nom, prenom, email, ...(role === 'recruteur' ? { entreprise: entreprise || null } : {}) });
          } catch (e) {
            await S.comptesKeycloak.supprimer(keycloakId).catch(() => {});
            throw e;
          }
          await rafraichirComptes();
        }),
      modifierUtilisateur: (id, patch) =>
        ecritures(async () => {
          const u = dbRef.current.utilisateurs.find((x) => x.id === id);
          if (patch.role && patch.role !== u.role) {
            throw new ApiError("Le changement de rôle sera géré par Keycloak : il n'est pas encore disponible.");
          }
          const comptes = S.comptesDe(u.role);
          const identite = { ...u, ...patch };
          if (['prenom', 'nom', 'email', 'entreprise'].some((k) => k in patch)) {
            if (['prenom', 'nom', 'email'].some((k) => k in patch && patch[k] !== u[k])) {
              // Keycloak d'abord : un e-mail déjà pris y est refusé, et le profil reste alors inchangé.
              const soiMeme = u.id === dbRef.current.session;
              await S.comptesKeycloak.identite(soiMeme ? null : u.keycloakId,
                { prenom: identite.prenom, nom: identite.nom, email: identite.email });
              if (soiMeme) await Auth.renouvelerJeton().catch(() => {});
            }
            if (u.role === 'candidat') {
              appliquerCandidat(await S.candidats.modifier(id, M.profilVersRequete(identite, profilActuel(id))));
            } else {
              await comptes.modifier(id, {
                nom: identite.nom, prenom: identite.prenom, email: identite.email,
                telephone: u.telephone || null, entreprise: identite.entreprise ?? null,
              });
            }
          }
          if ('actif' in patch && patch.actif !== u.actif) {
            await S.comptesKeycloak.activation(u.keycloakId, patch.actif);
            await (patch.actif ? comptes.activer(id) : comptes.desactiver(id));
          }
          await rafraichirComptes();
        }),
      supprimerUtilisateur: (id) =>
        ecritures(async () => {
          const u = dbRef.current.utilisateurs.find((x) => x.id === id);
          await S.comptesDe(u.role).supprimer(id);
          await S.comptesKeycloak.supprimer(u.keycloakId).catch(() => {});
          await rafraichirComptes();
          await rafraichirOffres();
        }),

      // Contact : le message arrive dans les notifications des administrateurs.
      envoyerMessage: ({ nom, email, sujet, message }) =>
        ecritures(async () => {
          if (!Auth.estConnecte()) throw new ApiError('Connectez-vous pour envoyer un message à l’équipe.');
          const admins = dbRef.current.utilisateurs.filter((u) => u.role === 'admin' && u.actif);
          if (!admins.length) throw new ApiError("Aucun administrateur n'est disponible pour recevoir le message.");
          await Promise.all(admins.map((a) => S.notifications.creer({
            destinataireId: a.keycloakId, type: 'SYSTEME', titre: `Message de ${nom} : ${sujet}`,
            texte: `${message}\n\nRépondre à : ${email}`,
          })));
        }),

      // Notifications et événements
      marquerLue: (id) =>
        ecritures(async () => {
          await S.notifications.lue(id);
          majDb((s) => ({ ...s, notifications: s.notifications.map((n) => (n.id === id ? { ...n, lue: true } : n)) }));
        }),
      toutMarquerLu: (userId) =>
        ecritures(async () => {
          const u = dbRef.current.utilisateurs.find((x) => x.id === userId);
          await S.notifications.toutesLues(u.keycloakId);
          majDb((s) => ({ ...s, notifications: s.notifications.map((n) => (n.userId === userId ? { ...n, lue: true } : n)) }));
        }),
      // Inscription à un événement : enregistrée côté serveur (offre-service), donc conservée d'un appareil à l'autre.
      basculerInscription(userId, evenementId) {
        const deja = (dbRef.current.inscriptions[userId] ?? []).includes(evenementId);
        return ecritures(async () => {
          if (deja) await S.inscriptions.quitter(evenementId);
          else await S.inscriptions.rejoindre(evenementId);
          majDb((s) => {
            const actuelles = s.inscriptions[userId] ?? [];
            const suivantes = deja ? actuelles.filter((e) => e !== evenementId) : [...new Set([...actuelles, evenementId])];
            return { ...s, inscriptions: { ...s.inscriptions, [userId]: suivantes } };
          });
        });
      },
    };
  }, [majDb]);

  // Chargement initial des données publiques
  const charger = useCallback(async () => {
    setChargement({ pret: false, erreur: null });
    try {
      try {
        await Auth.demarrer();
      } catch (e) {
        console.error('Initialisation Keycloak échouée', e);
        throw new ApiError(`Keycloak est injoignable (${e?.error ?? e?.message ?? 'erreur inconnue'}). Vérifiez qu'il est démarré : http://localhost:8080/realms/recrutement`);
      }
      let moi = null;
      if (Auth.estConnecte()) {
        let role = Auth.roleApplication();
        if (!role) {
          // Compte créé par l'inscription sans rôle : on lui attribue « candidat » puis on renouvelle le jeton.
          try {
            await S.comptesKeycloak.roleInitial();
            await Auth.renouvelerJeton();
          } catch (e) {
            console.warn('Attribution du rôle initial impossible', e);
          }
          role = Auth.roleApplication();
        }
        if (!role) throw new ApiError("Ce compte n'a aucun rôle (candidat, recruteur ou administrateur). Déconnectez-vous puis reconnectez-vous.");
        try {
          moi = { role, profil: await S.moiDe(role) };
        } catch (e) {
          // Premier passage simultané de deux requêtes : le profil vient d'être créé, on relit.
          if (e instanceof ApiError && e.status === 409) moi = { role, profil: await S.moiDe(role) };
          else throw e;
        }
      }
      if (moi?.profil?.keycloakId && moi.role === 'candidat') {
        const url = await S.fichiers.photo(moi.profil.keycloakId).catch(() => null);
        if (url) photos.set(moi.profil.keycloakId, url);
      }
      await actions.rafraichirPublic();
      if (moi) {
        const u = M.utilisateur(moi.profil, moi.role);
        majDb((s) => ({
          ...s,
          session: u.id,
          utilisateurs: s.utilisateurs.some((x) => x.id === u.id) ? s.utilisateurs : [...s.utilisateurs, u],
        }));
      }
      setChargement({ pret: true, erreur: null });
    } catch (e) {
      setChargement({ pret: false, erreur: messageDe(e) });
    }
  }, [actions]);
  useEffect(() => { charger(); }, [charger]);

  // Données de l'utilisateur connecté + rafraîchissement régulier (la saga de candidature est asynchrone)
  useEffect(() => {
    if (!chargement.pret || !db.session) return undefined;
    actions.rafraichirPrive().catch(() => {});
    let tour = 0;
    const t = setInterval(() => {
      if (document.hidden) return;
      tour += 1;
      actions.rafraichirPrive().catch(() => {});
      if (tour % 5 === 0) actions.rafraichirPublic().catch(() => {});
    }, DELAI_RAFRAICHISSEMENT);
    return () => clearInterval(t);
  }, [chargement.pret, db.session, actions]);

  const valeur = useMemo(() => {
    const utilisateur = db.utilisateurs.find((u) => u.id === db.session && u.actif) ?? null;
    const profilDe = (id) => ({ ...profilVide(), ...db.profils[id] });
    return {
      ...db,
      ...actions,
      toast,
      pret: chargement.pret,
      erreurChargement: chargement.erreur,
      recharger: charger,
      utilisateur,
      profilDe,
      utilisateurDe: (id) => db.utilisateurs.find((u) => u.id === id),
      utilisateurParEmail: (email) => db.utilisateurs.find((u) => u.email.toLowerCase() === email.trim().toLowerCase()),
      offreDe: (id) => db.offres.find((o) => o.id === id),
      estOuverte: (o) => o.statut === 'Publiée' && (!o.limite || o.limite >= isoJour()),
      nbCandidatures: (o) => db.candidatures.filter((c) => c.offreId === o.id).length,
    };
  }, [db, actions, toast, chargement, charger]);

  return <StoreContext.Provider value={valeur}>{children}</StoreContext.Provider>;
}

export const useStore = () => useContext(StoreContext);

/** Données du candidat connecté. */
export function useCandidat() {
  const store = useStore();
  const { utilisateur, candidatures, profilDe } = store;
  return {
    ...store,
    // Les pages d'offres sont aussi publiques : sans utilisateur connecté, pas de profil ni de candidatures
    profil: utilisateur ? profilDe(utilisateur.id) : null,
    mesCandidatures: utilisateur ? candidatures.filter((c) => c.candidatId === utilisateur.id) : [],
  };
}

/** Termine l'analyse du CV en attente, quelle que soit la page affichée (délai simulé). */
export function useAnalyseCv() {
  const { utilisateur, profilDe, terminerAnalyseCv } = useStore();
  const id = utilisateur?.id;
  const cv = id && profilDe(id).cv;
  useEffect(() => {
    if (cv?.etat !== 'analyse') return undefined;
    const t = setTimeout(async () => {
      const fichier = fichiersCv.get(id);
      terminerAnalyseCv(id, Boolean(fichier) && (await estProtege(fichier)));
    }, 1500);
    return () => clearTimeout(t);
  }, [id, cv?.etat, cv?.nom, cv?.taille, terminerAnalyseCv]);
}

/** Offres et candidatures assignées au recruteur connecté. */
export function useRecruteur() {
  const store = useStore();
  const mesOffres = store.offres.filter((o) => o.assignes.includes(store.utilisateur.id));
  const ids = new Set(mesOffres.map((o) => o.id));
  return { ...store, mesOffres, mesCandidatures: store.candidatures.filter((c) => ids.has(c.offreId)) };
}
