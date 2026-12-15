import { createContext, useContext, useEffect, useMemo, useState } from 'react';
import { creerDonnees, profilVide } from '../data/seed';
import { NOTES_STATUT } from '../data/constantes';
import { analyser, extraireCompetences } from '../lib/analyse';
import { estProtege, fichiersCv } from '../lib/cv';
import { isoJour, isoMaintenant, nomComplet, nouvelId } from '../lib/format';

/**
 * État de l'application, conservé dans le navigateur (localStorage).
 * Pour brancher une API, remplacez le corps des actions : les pages n'ont pas à changer.
 */
const CLE = 'recruitai:v2';
const StoreContext = createContext(null);

function charger() {
  try {
    const brut = localStorage.getItem(CLE);
    if (brut) return JSON.parse(brut);
  } catch {
    /* stockage indisponible ou illisible : données de départ */
  }
  return creerDonnees();
}

const remplacer = (liste, id, patch) => liste.map((x) => (x.id === id ? { ...x, ...patch } : x));
const notif = (userId, type, titre, texte) => ({
  id: nouvelId(), userId, type, titre, texte, date: isoMaintenant(), lue: false,
});

export function StoreProvider({ children }) {
  const [db, setDb] = useState(charger);
  const [toast, setToast] = useState(null);

  useEffect(() => {
    try {
      localStorage.setItem(CLE, JSON.stringify(db));
    } catch {
      /* stockage plein ou bloqué : l'application fonctionne sans persistance */
    }
  }, [db]);

  useEffect(() => {
    if (!toast) return undefined;
    const t = setTimeout(() => setToast(null), 3500);
    return () => clearTimeout(t);
  }, [toast]);

  const actions = useMemo(
    () => ({
      notifier: (texte) => setToast({ id: nouvelId(), texte }),

      // Session
      ouvrirSession: (id) => setDb((s) => ({ ...s, session: id })),
      deconnexion: () => setDb((s) => ({ ...s, session: null })),
      reinitialiser: () => setDb(creerDonnees()),

      inscrire(infos) {
        const id = nouvelId();
        setDb((s) => ({
          ...s,
          session: id,
          utilisateurs: [{ id, role: 'candidat', actif: true, inscription: isoJour(), ...infos }, ...s.utilisateurs],
          profils: { ...s.profils, [id]: profilVide() },
          notifications: [
            ...s.utilisateurs
              .filter((u) => u.role === 'admin')
              .map((u) => notif(u.id, 'compte', 'Nouveau compte candidat', `${nomComplet(infos)} a créé un compte candidat.`)),
            ...s.notifications,
          ],
        }));
      },

      // Profil et CV
      majProfil: (id, patch) =>
        setDb((s) => ({ ...s, profils: { ...s.profils, [id]: { ...profilVide(), ...s.profils[id], ...patch } } })),

      terminerAnalyseCv: (id, echec) =>
        setDb((s) => {
          const profil = s.profils[id];
          const cv = { ...profil.cv, etat: echec ? 'erreur' : 'ok', competences: echec ? [] : extraireCompetences(profil) };
          const suivant = { ...profil, cv };
          return {
            ...s,
            profils: { ...s.profils, [id]: suivant },
            candidatures: s.candidatures.map((c) =>
              c.candidatId === id && !c.analyse && !echec
                ? { ...c, analyse: analyser(suivant, s.offres.find((o) => o.id === c.offreId)) }
                : c),
          };
        }),

      // Candidatures
      postuler(candidatId, offreId, { cv, message }) {
        setDb((s) => {
          if (s.candidatures.some((c) => c.candidatId === candidatId && c.offreId === offreId)) return s;
          const offre = s.offres.find((o) => o.id === offreId);
          const candidat = s.utilisateurs.find((u) => u.id === candidatId);
          const date = isoMaintenant();
          return {
            ...s,
            candidatures: [
              {
                id: nouvelId(), candidatId, offreId, date, cv, message, statut: 'Soumise',
                // Tant que le CV importé n'est pas analysé, le score est indisponible.
                analyse: s.profils[candidatId]?.cv?.etat === 'ok' ? analyser(s.profils[candidatId], offre) : null,
                historique: [{ statut: 'Soumise', date }],
              },
              ...s.candidatures,
            ],
            notifications: [
              notif(candidatId, 'confirmation', 'Confirmation de candidature',
                `Votre candidature pour « ${offre.titre} » chez ${offre.entreprise} a bien été enregistrée.`),
              ...offre.assignes.map((id) =>
                notif(id, 'candidature', 'Nouvelle candidature reçue', `${nomComplet(candidat)} a postulé à votre offre « ${offre.titre} ».`)),
              ...s.notifications,
            ],
          };
        });
      },
      changerStatut(id, statut) {
        setDb((s) => {
          const c = s.candidatures.find((x) => x.id === id);
          const offre = s.offres.find((o) => o.id === c.offreId);
          return {
            ...s,
            candidatures: remplacer(s.candidatures, id, {
              statut,
              historique: [{ statut, date: isoMaintenant(), note: NOTES_STATUT[statut] }, ...c.historique],
            }),
            notifications: [
              notif(c.candidatId, 'statut', `Statut mis à jour : ${statut}`,
                `Votre candidature pour « ${offre.titre} » chez ${offre.entreprise} est passée au statut ${statut}.`),
              ...s.notifications,
            ],
          };
        });
      },
      relancerAnalyse: (id) =>
        setDb((s) => {
          const c = s.candidatures.find((x) => x.id === id);
          if (!c) return s;
          const offre = s.offres.find((o) => o.id === c.offreId);
          // L'analyse détaillée fournie avec les données de départ est conservée telle quelle.
          const analyse = c.analyse?.resume ? c.analyse : analyser(s.profils[c.candidatId] ?? profilVide(), offre);
          return { ...s, candidatures: remplacer(s.candidatures, id, { analyse }) };
        }),

      // Offres
      creerOffre: (offre) =>
        setDb((s) => ({ ...s, offres: [{ ...offre, id: nouvelId(), assignes: [s.session] }, ...s.offres] })),
      modifierOffre: (id, patch) => setDb((s) => ({ ...s, offres: remplacer(s.offres, id, patch) })),
      supprimerOffre: (id) =>
        setDb((s) => ({
          ...s,
          offres: s.offres.filter((o) => o.id !== id),
          candidatures: s.candidatures.filter((c) => c.offreId !== id),
        })),

      // Utilisateurs
      ajouterUtilisateur: (infos) =>
        setDb((s) => ({
          ...s,
          utilisateurs: [{ id: nouvelId(), actif: true, inscription: isoJour(), ...infos }, ...s.utilisateurs],
        })),
      modifierUtilisateur: (id, patch) => setDb((s) => ({ ...s, utilisateurs: remplacer(s.utilisateurs, id, patch) })),
      supprimerUtilisateur: (id) =>
        setDb((s) => ({
          ...s,
          utilisateurs: s.utilisateurs.filter((u) => u.id !== id),
          candidatures: s.candidatures.filter((c) => c.candidatId !== id),
          notifications: s.notifications.filter((n) => n.userId !== id),
          offres: s.offres.map((o) => ({ ...o, assignes: o.assignes.filter((x) => x !== id) })),
        })),

      // Contact : le message arrive dans les notifications des administrateurs.
      envoyerMessage: ({ nom, email, sujet, message }) =>
        setDb((s) => ({
          ...s,
          notifications: [
            ...s.utilisateurs
              .filter((u) => u.role === 'admin')
              .map((u) => notif(u.id, 'message', `Message de ${nom} : ${sujet}`, `${message}\n\nRépondre à : ${email}`)),
            ...s.notifications,
          ],
        })),

      // Notifications et événements
      marquerLue: (id) => setDb((s) => ({ ...s, notifications: remplacer(s.notifications, id, { lue: true }) })),
      toutMarquerLu: (userId) =>
        setDb((s) => ({
          ...s,
          notifications: s.notifications.map((n) => (n.userId === userId ? { ...n, lue: true } : n)),
        })),
      basculerInscription: (userId, evenementId) =>
        setDb((s) => {
          const actuelles = s.inscriptions[userId] ?? [];
          const suivantes = actuelles.includes(evenementId)
            ? actuelles.filter((e) => e !== evenementId)
            : [...actuelles, evenementId];
          return { ...s, inscriptions: { ...s.inscriptions, [userId]: suivantes } };
        }),
    }),
    [],
  );

  const valeur = useMemo(() => {
    const utilisateur = db.utilisateurs.find((u) => u.id === db.session && u.actif) ?? null;
    const profilDe = (id) => ({ ...profilVide(), ...db.profils[id] });
    return {
      ...db,
      ...actions,
      toast,
      utilisateur,
      profilDe,
      utilisateurDe: (id) => db.utilisateurs.find((u) => u.id === id),
      offreDe: (id) => db.offres.find((o) => o.id === id),
      estOuverte: (o) => o.statut === 'Publiée' && o.limite >= isoJour(),
      nbCandidatures: (o) =>
        (o.candidaturesArchivees ?? 0) + db.candidatures.filter((c) => c.offreId === o.id).length,
    };
  }, [db, actions, toast]);

  return <StoreContext.Provider value={valeur}>{children}</StoreContext.Provider>;
}

export const useStore = () => useContext(StoreContext);

/** Données du candidat connecté. */
export function useCandidat() {
  const store = useStore();
  const { utilisateur, candidatures, profilDe } = store;
  return {
    ...store,
    profil: profilDe(utilisateur.id),
    mesCandidatures: candidatures.filter((c) => c.candidatId === utilisateur.id),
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
