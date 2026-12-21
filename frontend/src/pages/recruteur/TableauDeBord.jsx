import { Briefcase, CircleCheck, Clock, Plus, Users } from 'lucide-react';
import { Page } from '../../components/Layouts';
import { LienOffre } from '../../components/offres';
import { Badge, Bouton, Carte, Lien, Statistiques, Tableau, Vide } from '../../components/ui';
import { useRecruteur } from '../../context/StoreContext';
import { EN_ATTENTE } from '../../data/constantes';
import { formatDate, nomComplet } from '../../lib/format';
import { Score } from './Candidatures';

export default function TableauDeBord() {
  const { utilisateur, utilisateurDe, offreDe, mesOffres, mesCandidatures, estOuverte, nbCandidatures } = useRecruteur();
  const actives = mesOffres.filter(estOuverte);
  return (
    <Page titre="Tableau de bord recruteur">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h2 className="text-headline-lg text-on-surface">Bonjour, {nomComplet(utilisateur)}</h2>
          <p className="text-body-md text-text-secondary">{[utilisateur.entreprise, 'Suivi de vos offres et candidatures assignées.'].filter(Boolean).join(' — ')}</p>
        </div>
        <Bouton to="/recruteur/offres/nouvelle" taille="lg" icone={Plus}>Créer une offre</Bouton>
      </div>
      <Statistiques
        items={[
          { libelle: 'Offres actives', valeur: actives.length, icone: Briefcase },
          { libelle: 'Total des candidatures', valeur: mesCandidatures.length, icone: Users },
          { libelle: "En attente d'évaluation", valeur: mesCandidatures.filter((c) => EN_ATTENTE.includes(c.statut)).length, icone: Clock, ton: 'alerte' },
          { libelle: 'Présélectionnés', valeur: mesCandidatures.filter((c) => c.statut === 'Présélectionnée').length, icone: CircleCheck, ton: 'succes' },
        ]}
      />
      <div className="grid grid-cols-1 xl:grid-cols-12 gap-6 items-start">
        <section className="xl:col-span-8 flex flex-col gap-4 min-w-0">
          <div className="flex items-center justify-between">
            <h2 className="text-headline-md text-on-surface">Candidatures récentes</h2>
            <Lien to="/recruteur/candidatures">Voir toutes</Lien>
          </div>
          <Tableau
            vide="Aucune candidature reçue"
            lignes={mesCandidatures.slice(0, 5)}
            colonnes={[
              { titre: 'Candidat', classe: 'text-on-surface', rendu: (c) => nomComplet(utilisateurDe(c.candidatId)) },
              { titre: 'Offre', rendu: (c) => offreDe(c.offreId)?.titre ?? '—' },
              { titre: 'Score IA', rendu: (c) => <Score analyse={c.analyse} /> },
              { titre: 'Statut', rendu: (c) => <Badge>{c.statut}</Badge> },
              { titre: 'Action', droite: true, rendu: (c) => <Lien to={`/recruteur/candidatures/${c.id}`}>Examiner</Lien> },
            ]}
          />
        </section>
        <section className="xl:col-span-4 flex flex-col gap-4">
          <div className="flex items-center justify-between">
            <h2 className="text-headline-md text-on-surface">Offres actives</h2>
            <Lien to="/recruteur/offres">Gérer</Lien>
          </div>
          <Carte as="div" className="p-4 flex flex-col gap-3">
            {actives.length === 0 && <Vide titre="Aucune offre active" />}
            {actives.slice(0, 3).map((o) => (
              <LienOffre key={o.id} to={`/recruteur/offres/${o.id}/modifier`} titre={o.titre} detail={`${nbCandidatures(o)} candidatures • Limite : ${formatDate(o.limite)}`} />
            ))}
          </Carte>
        </section>
      </div>
    </Page>
  );
}
