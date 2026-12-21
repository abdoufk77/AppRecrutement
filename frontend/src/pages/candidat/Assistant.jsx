import Chat from '../../components/Chat';
import { Page } from '../../components/Layouts';
import { useCandidat } from '../../context/StoreContext';
import { QUESTIONS_CANDIDAT, repondreCandidat } from '../../lib/assistant';
import { assistantIa } from '../../api/services';

/** Résumé textuel des données du candidat envoyé à l'assistant (jamais de données d'autres utilisateurs). */
function contexteCandidat({ profil, utilisateur, offres, mesCandidatures }) {
  const l = (t) => (t && t.length ? t.join(', ') : 'aucune');
  const ouvertes = offres.filter((o) => o.statut === 'Publiée').slice(0, 12);
  return [
    `Candidat : ${utilisateur.prenom}`,
    `Compétences : ${l(profil.competences)}`,
    `CV : ${profil.cv ? profil.cv.nom : 'non importé'}`,
    `Nombre de candidatures : ${mesCandidatures.length}`,
    'Offres ouvertes :',
    ...ouvertes.map((o) => `- ${o.titre} (${o.entreprise}, ${o.ville}, ${o.contrat})`),
  ].join('\n');
}

export default function Assistant() {
  const { utilisateur, profil, offres, mesCandidatures } = useCandidat();
  const { cv } = profil;
  return (
    <Page titre="Assistant IA" largeur="5xl">
      <Chat
        nom="Assistant RecruitAI"
        notice="L'assistant IA fournit uniquement des recommandations basées sur votre profil et n'expose aucune donnée d'autres utilisateurs."
        accueil={{
          texte: `Bonjour ${utilisateur.prenom} ! ${cv ? `J'ai analysé votre CV (**${cv.nom}**).` : "Vous n'avez pas encore importé de CV."} Comment puis-je vous aider dans votre recherche aujourd'hui ?`,
        }}
        exemple={mesCandidatures.length ? QUESTIONS_CANDIDAT[3] : undefined}
        questions={QUESTIONS_CANDIDAT}
        placeholder="Posez votre question sur votre CV ou les offres de stage..."
        repondreInitial={(q) => repondreCandidat(q, { profil, offres, candidatures: mesCandidatures })}
        repondre={async (q, historique) => {
          try {
            const { reponse } = await assistantIa.poser({
              message: q.slice(0, 1000),
              historique: (historique ?? []).slice(0, -1).map((m) => ({ ...m, texte: m.texte.slice(0, 2000) })),
              contexte: contexteCandidat({ profil, utilisateur, offres, mesCandidatures }).slice(0, 6000),
              espace: 'candidat',
            });
            return { texte: reponse };
          } catch {
            // Assistant IA indisponible (quota, clé absente, panne) : réponses locales de démonstration.
            return repondreCandidat(q, { profil, offres, candidatures: mesCandidatures });
          }
        }}
      />
    </Page>
  );
}
