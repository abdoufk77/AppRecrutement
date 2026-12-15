import Chat from '../../components/Chat';
import { Page } from '../../components/Layouts';
import { useCandidat } from '../../context/StoreContext';
import { QUESTIONS_CANDIDAT, repondreCandidat } from '../../lib/assistant';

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
        repondre={(q) => repondreCandidat(q, { profil, offres, candidatures: mesCandidatures })}
      />
    </Page>
  );
}
