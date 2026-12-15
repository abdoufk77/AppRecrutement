import Chat from '../../components/Chat';
import { Page } from '../../components/Layouts';
import { useRecruteur } from '../../context/StoreContext';
import { QUESTIONS_RECRUTEUR, repondreRecruteur } from '../../lib/assistant';

export default function Assistant() {
  const { mesCandidatures, offreDe, utilisateurDe, profilDe } = useRecruteur();
  // Les réponses portent sur l'offre ayant reçu la candidature la plus récente.
  const offre = mesCandidatures[0] && offreDe(mesCandidatures[0].offreId);
  const lignes = mesCandidatures
    .filter((c) => c.offreId === offre?.id)
    .map((c) => ({ candidature: c, analyse: c.analyse, candidat: utilisateurDe(c.candidatId), profil: profilDe(c.candidatId) }));
  return (
    <Page titre="Assistant IA recruteur" largeur="5xl">
      <Chat
        nom="Assistant IA recruteur"
        notice="L'assistant utilise uniquement les données de recrutement qui vous sont assignées et ne prend aucune décision finale."
        exemple={QUESTIONS_RECRUTEUR[3]}
        questions={QUESTIONS_RECRUTEUR}
        placeholder="Posez une question sur vos offres ou candidatures assignées..."
        repondre={(q) => repondreRecruteur(q, { offre, lignes })}
      />
    </Page>
  );
}
