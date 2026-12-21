import { useParams } from 'react-router-dom';
import { Building2, Users } from 'lucide-react';
import Introuvable from '../../components/Introuvable';
import { Page } from '../../components/Layouts';
import { LienOffre } from '../../components/offres';
import { Badge, Bouton, Carte, Etiquettes, FilAriane } from '../../components/ui';
import { useCandidat } from '../../context/StoreContext';
import { ENTREPRISES } from '../../data/seed';
import { formatDate } from '../../lib/format';
import { usePrefixeOffres } from '../../lib/prefixe';

export default function DetailOffre() {
  const { id } = useParams();
  const { offres, offreDe, estOuverte, mesCandidatures, utilisateur } = useCandidat();
  const prefixe = usePrefixeOffres();
  const offre = offreDe(id);
  if (!offre || offre.statut === 'Brouillon') return <Introuvable titre="Détail de l'offre" retour={`${prefixe}/offres`} label="Retour aux offres" />;

  const candidature = mesCandidatures.find((c) => c.offreId === id);
  const entreprise = ENTREPRISES[offre.entreprise];
  const commun = (o) => o.competences.filter((c) => offre.competences.includes(c)).length;
  const similaires = offres
    .filter((o) => o.id !== id && estOuverte(o) && o.domaine === offre.domaine)
    .sort((a, b) => commun(b) - commun(a))
    .slice(0, 2);

  return (
    <Page titre="Détail de l'offre">
      <FilAriane items={[{ label: 'Offres', to: `${prefixe}/offres` }, { label: offre.titre }]} />
      <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start">
        <div className="lg:col-span-8 flex flex-col gap-6">
          <Carte className="p-6 flex flex-col gap-4">
            <div className="flex flex-col sm:flex-row sm:items-start justify-between gap-4">
              <div className="flex flex-col gap-1.5">
                <div className="flex flex-wrap items-center gap-2"><Badge>{offre.contrat}</Badge><Badge>{offre.domaine}</Badge></div>
                <h2 className="text-headline-lg text-on-surface">{offre.titre}</h2>
                <p className="text-body-md text-text-secondary">{offre.entreprise} • {offre.ville}</p>
              </div>
              {candidature ? (
                <Bouton to={`/candidat/candidatures/${candidature.id}`} variante="secondaire" taille="lg">Voir ma candidature</Bouton>
              ) : estOuverte(offre) && !utilisateur ? (
                // Consulter est libre ; postuler demande une connexion (retour automatique sur le formulaire)
                <Bouton to="/connexion/candidat" state={{ retour: `/candidat/offres/${id}/postuler` }} taille="lg">Se connecter pour postuler</Bouton>
              ) : estOuverte(offre) && utilisateur.role !== 'candidat' ? (
                <Bouton disabled taille="lg">Réservé aux candidats</Bouton>
              ) : estOuverte(offre) ? (
                <Bouton to={`/candidat/offres/${id}/postuler`} taille="lg">Postuler</Bouton>
              ) : (
                <Bouton disabled taille="lg">Offre clôturée</Bouton>
              )}
            </div>
            <dl className="grid grid-cols-2 sm:grid-cols-4 gap-4 pt-4 border-t border-outline">
              {[['Localisation', offre.ville], ['Type de contrat', offre.contrat], ['Durée', offre.duree], ['Date limite', formatDate(offre.limite)]].map(([k, v]) => (
                <div key={k}>
                  <dt className="text-label-sm text-text-muted">{k}</dt>
                  <dd className="text-body-md text-on-surface tabular-nums">{v}</dd>
                </div>
              ))}
            </dl>
          </Carte>

          <Carte className="p-6 flex flex-col gap-6">
            {offre.description && (
              <div className="flex flex-col gap-2">
                <h3 className="text-title-lg text-on-surface">Description du poste</h3>
                <p className="text-body-md text-text-secondary max-w-prose whitespace-pre-line">{offre.description}</p>
              </div>
            )}
            {offre.responsabilites.length > 0 && (
              <div className="flex flex-col gap-2">
                <h3 className="text-title-lg text-on-surface">Responsabilités</h3>
                <ul className="list-disc pl-5 flex flex-col gap-2 text-body-md text-text-secondary">
                  {offre.responsabilites.map((r) => <li key={r}>{r}</li>)}
                </ul>
              </div>
            )}
            <div className="flex flex-col gap-3">
              <h3 className="text-title-lg text-on-surface">Compétences requises</h3>
              <Etiquettes items={offre.competences} />
            </div>
          </Carte>
        </div>

        <aside className="lg:col-span-4 flex flex-col gap-6">
          {entreprise && (
            <Carte className="p-6 flex flex-col gap-3">
              <h3 className="text-title-md text-on-surface">À propos de {offre.entreprise}</h3>
              <p className="text-body-sm text-text-secondary">{entreprise.description}</p>
              <div className="pt-3 border-t border-outline flex flex-col gap-2 text-body-sm text-text-secondary">
                <span className="inline-flex items-center gap-2"><Building2 className="w-4 h-4 text-text-muted" aria-hidden="true" />Secteur : {entreprise.secteur}</span>
                <span className="inline-flex items-center gap-2"><Users className="w-4 h-4 text-text-muted" aria-hidden="true" />Taille : {entreprise.taille}</span>
              </div>
            </Carte>
          )}
          {similaires.length > 0 && (
            <Carte className="p-6 flex flex-col gap-4">
              <h3 className="text-title-md text-on-surface">Offres similaires</h3>
              <div className="flex flex-col gap-3">
                {similaires.map((o) => <LienOffre key={o.id} to={`${prefixe}/offres/${o.id}`} titre={o.titre} detail={`${o.entreprise} • ${o.ville}`} />)}
              </div>
            </Carte>
          )}
        </aside>
      </div>
    </Page>
  );
}
