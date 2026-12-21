import { useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { Page } from '../../components/Layouts';
import { Badge, Carte, Lien, Recherche, Selection, Tableau } from '../../components/ui';
import { useRecruteur } from '../../context/StoreContext';
import { STATUTS } from '../../data/constantes';
import { correspond, formatDate, nomComplet } from '../../lib/format';

export const Score = ({ analyse }) =>
  analyse ? (
    <span className={`text-label-md tabular-nums whitespace-nowrap ${analyse.score >= 80 ? 'text-on-success-soft' : 'text-on-surface'}`}>{analyse.score} %</span>
  ) : (
    <span className="text-body-sm text-text-muted">Indisponible</span>
  );

export default function Candidatures() {
  const { mesOffres, mesCandidatures, offreDe, utilisateurDe, profilDe } = useRecruteur();
  const [params, setParams] = useSearchParams();
  const offreId = params.get('offre') ?? '';
  const [q, setQ] = useState('');
  const [statut, setStatut] = useState('');
  const offre = mesOffres.find((o) => o.id === offreId);
  const lignes = mesCandidatures.filter(
    (c) => (!offreId || c.offreId === offreId) && (!statut || c.statut === statut) && correspond(q, nomComplet(utilisateurDe(c.candidatId))),
  );
  const vide =
    offre?.candidaturesArchivees && !q && !statut
      ? `Les ${offre.candidaturesArchivees} candidatures de cette offre ont été archivées`
      : 'Aucune candidature ne correspond à votre recherche';

  return (
    <Page titre="Candidatures">
      <Carte className="p-4 grid grid-cols-1 md:grid-cols-12 gap-3">
        <Recherche valeur={q} onChange={setQ} label="Rechercher par nom de candidat" placeholder="Rechercher un candidat..." className="md:col-span-4" />
        <Selection
          aria-label="Filtrer par offre assignée" vide="Toutes mes offres assignées" className="md:col-span-5"
          options={mesOffres.filter((o) => o.statut !== 'Brouillon').map((o) => [o.id, o.titre])}
          value={offreId} onChange={(v) => setParams(v ? { offre: v } : {}, { replace: true })}
        />
        <Selection aria-label="Filtrer par statut" vide="Tous les statuts" options={STATUTS} value={statut} onChange={setStatut} className="md:col-span-3" />
      </Carte>
      <Tableau
        key={`${offreId}|${statut}|${q}`}
        parPage={10}
        vide={vide}
        lignes={lignes}
        colonnes={[
          { titre: 'Candidat', classe: 'text-on-surface', rendu: (c) => nomComplet(utilisateurDe(c.candidatId)) },
          { titre: 'Formation', classe: 'text-body-sm text-text-secondary', rendu: (c) => profilDe(c.candidatId).formations[0]?.titre ?? 'Non renseignée' },
          { titre: 'Offre', rendu: (c) => offreDe(c.offreId)?.titre ?? '—' },
          { titre: 'Soumission', classe: 'text-text-muted tabular-nums', rendu: (c) => formatDate(c.date) },
          { titre: 'Score IA', rendu: (c) => <Score analyse={c.analyse} /> },
          { titre: 'Statut', rendu: (c) => <Badge>{c.statut}</Badge> },
          { titre: 'Action', droite: true, rendu: (c) => <Lien to={`/recruteur/candidatures/${c.id}`}>Voir la candidature</Lien> },
        ]}
      />
    </Page>
  );
}
