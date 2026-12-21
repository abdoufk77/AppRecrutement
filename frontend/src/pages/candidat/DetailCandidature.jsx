import { useParams } from 'react-router-dom';
import { FileText, Info } from 'lucide-react';
import Introuvable from '../../components/Introuvable';
import { Page } from '../../components/Layouts';
import { Alerte, Badge, Bouton, Carte, FilAriane, Lien } from '../../components/ui';
import { useCandidat } from '../../context/StoreContext';
import { NOTES_STATUT } from '../../data/constantes';
import { formatDateHeure } from '../../lib/format';

const suite = (statut, entreprise) =>
  ({
    Présélectionnée: `L'équipe de recrutement de ${entreprise} vous contactera prochainement par e-mail pour planifier votre entretien.`,
    Acceptée: `L'équipe de recrutement de ${entreprise} vous contactera pour la suite.`,
    Refusée: "Votre profil n'a pas été retenu. D'autres offres correspondent peut-être à vos compétences.",
    Annulée: 'Cette candidature est annulée : elle a été retirée, ou l\'offre n\'est plus disponible.',
    'En attente': "L'offre est en cours de validation. Le statut sera actualisé automatiquement dans quelques secondes.",
  })[statut] ?? 'Votre dossier est en cours de traitement. Vous serez averti de chaque changement de statut.';

export default function DetailCandidature() {
  const { id } = useParams();
  const { mesCandidatures, offreDe, annulerCandidature } = useCandidat();
  const candidature = mesCandidatures.find((c) => c.id === id);
  if (!candidature) return <Introuvable titre="Détail de la candidature" retour="/candidat/candidatures" label="Retour à mes candidatures" />;
  const offre = offreDe(candidature.offreId);
  const { statut, historique } = candidature;

  return (
    <Page titre="Détail de la candidature" largeur="5xl">
      <FilAriane items={[{ label: 'Mes candidatures', to: '/candidat/candidatures' }, { label: `${offre.entreprise} — ${offre.contrat}` }]} />
      <Carte className="p-6 flex flex-col gap-4">
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
          <div>
            <h2 className="text-headline-md text-on-surface">{offre.titre}</h2>
            <p className="text-body-md text-text-secondary">{offre.entreprise} • {offre.ville}</p>
          </div>
          <Badge className="!px-3 !py-1 self-start sm:self-center">{statut}</Badge>
        </div>
        <dl className="grid grid-cols-1 sm:grid-cols-3 gap-4 pt-4 border-t border-outline text-body-md text-on-surface tabular-nums">
          <div><dt className="text-label-sm text-text-muted">Date de soumission</dt><dd>{formatDateHeure(candidature.date)}</dd></div>
          <div>
            <dt className="text-label-sm text-text-muted">CV soumis</dt>
            <dd><Lien to="/candidat/cv" className="inline-flex items-center gap-1.5 break-all"><FileText className="w-4 h-4 shrink-0" aria-hidden="true" />{candidature.cv}</Lien></dd>
          </div>
          <div><dt className="text-label-sm text-text-muted">Dernière mise à jour</dt><dd>{formatDateHeure(historique[0].date)}</dd></div>
        </dl>
      </Carte>

      <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start">
        <Carte className="lg:col-span-7 p-6 flex flex-col gap-5">
          <h3 className="text-title-lg text-on-surface">Historique des statuts</h3>
          <ol className="border-l border-outline ml-3 flex flex-col gap-6">
            {historique.map((h, i) => (
              <li key={`${h.date}-${h.statut}`} className="pl-6 relative">
                <span className={`absolute -left-2 top-1 w-4 h-4 rounded-full border-2 border-surface ${i ? 'bg-outline-strong' : 'bg-primary'}`} aria-hidden="true" />
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <span className="text-label-lg text-on-surface">{h.statut}</span>
                  <span className="text-body-sm text-text-muted tabular-nums">{formatDateHeure(h.date, ' • ')}</span>
                </div>
                <p className="text-body-sm text-text-secondary mt-1">{h.note ?? NOTES_STATUT[h.statut]}</p>
              </li>
            ))}
          </ol>
        </Carte>
        <Carte as="aside" className="lg:col-span-5 p-6 flex flex-col gap-4">
          <h3 className="text-title-md text-on-surface">Dernière mise à jour</h3>
          <Alerte icone={Info} titre={`Candidature ${statut.toLowerCase()}`}>{suite(statut, offre.entreprise)}</Alerte>
          <Bouton to={`/candidat/offres/${offre.id}`} variante="secondaire">Consulter l'offre d'origine</Bouton>
          {!['Acceptée', 'Refusée', 'Annulée'].includes(statut) && (
            <Bouton variante="danger" onClick={() => annulerCandidature(candidature.id)}>Retirer ma candidature</Bouton>
          )}
        </Carte>
      </div>
    </Page>
  );
}
