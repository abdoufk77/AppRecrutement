import { assistantIa } from '../../api/services';
import Chat from '../../components/Chat';
import { Page } from '../../components/Layouts';
import { useRecruteur } from '../../context/StoreContext';
import { nomComplet } from '../../lib/format';
import { QUESTIONS_RECRUTEUR, repondreRecruteur } from '../../lib/assistant';

const l = (t) => (t && t.length ? t.join(', ') : 'aucune');
const MAX_CONTEXTE = 6000;

/**
 * Résumé textuel des seules candidatures du recruteur connecté, envoyé à l'assistant.
 * L'offre de la candidature la plus récente passe en premier ; le texte est tronqué à la limite acceptée par le serveur.
 */
function contexteRecruteur({ utilisateur, offreCourante, offresRecruteur, mesCandidatures, utilisateurDe, profilDe }) {
  const parOffre = new Map();
  mesCandidatures.forEach((c) => parOffre.set(c.offreId, [...(parOffre.get(c.offreId) ?? []), c]));
  const ordre = [...parOffre.keys()].sort((a, b) => (a === offreCourante?.id ? -1 : b === offreCourante?.id ? 1 : 0));
  const blocs = ordre.map((offreId) => {
    const offre = offresRecruteur.find((o) => o.id === offreId);
    const entete = offre
      ? `Offre « ${offre.titre} » (${offre.contrat}, ${offre.ville}) — compétences exigées : ${l(offre.competences)}`
      : `Offre ${offreId}`;
    const candidats = parOffre.get(offreId).slice(0, 8).map((c) => {
      const cand = utilisateurDe(c.candidatId);
      const p = profilDe(c.candidatId);
      const a = c.analyse;
      return [
        `- ${cand ? nomComplet(cand) : 'Candidat'} — statut : ${c.statut}${a ? `, score : ${a.score} %` : ', analyse indisponible'}`,
        a ? `  Correspondantes : ${l(a.correspondantes)} ; manquantes : ${l(a.manquantes)}` : null,
        a?.resume ? `  Analyse : ${a.resume.slice(0, 300)}` : null,
        p ? `  Formation : ${p.formations?.[0]?.titre ?? 'non renseignée'} ; expérience : ${p.experiences?.[0]?.titre ?? 'non renseignée'} ; compétences : ${l(p.competences)}` : null,
        c.message ? `  Motivation : ${c.message.slice(0, 200)}` : null,
      ].filter(Boolean).join('\n');
    });
    return [entete, ...candidats].join('\n');
  });
  return [`Recruteur : ${utilisateur.prenom}`, `Candidatures reçues : ${mesCandidatures.length}`, ...blocs].join('\n\n').slice(0, MAX_CONTEXTE);
}

export default function Assistant() {
  const { utilisateur, mesCandidatures, mesOffres, offreDe, utilisateurDe, profilDe } = useRecruteur();
  // Les réponses locales de secours portent sur l'offre ayant reçu la candidature la plus récente.
  const offre = mesCandidatures[0] && offreDe(mesCandidatures[0].offreId);
  const lignes = mesCandidatures
    .filter((c) => c.offreId === offre?.id)
    .map((c) => ({ candidature: c, analyse: c.analyse, candidat: utilisateurDe(c.candidatId), profil: profilDe(c.candidatId) }));
  const local = (q) => repondreRecruteur(q, { offre, lignes });
  return (
    <Page titre="Assistant IA recruteur" largeur="5xl">
      <Chat
        nom="Assistant IA recruteur"
        notice="L'assistant utilise uniquement les données de recrutement qui vous sont assignées et ne prend aucune décision finale."
        exemple={QUESTIONS_RECRUTEUR[3]}
        questions={QUESTIONS_RECRUTEUR}
        placeholder="Posez une question sur vos offres ou candidatures assignées..."
        repondreInitial={local}
        repondre={async (q, historique) => {
          try {
            const { reponse } = await assistantIa.poser({
              message: q.slice(0, 1000),
              historique: (historique ?? []).slice(0, -1).map((m) => ({ ...m, texte: m.texte.slice(0, 2000) })),
              contexte: contexteRecruteur({ utilisateur, offreCourante: offre, offresRecruteur: mesOffres ?? [], mesCandidatures, utilisateurDe, profilDe }),
              espace: 'recruteur',
            });
            return { texte: reponse };
          } catch {
            // Assistant IA indisponible (quota, clé absente, panne) : réponses locales de démonstration.
            return local(q);
          }
        }}
      />
    </Page>
  );
}
