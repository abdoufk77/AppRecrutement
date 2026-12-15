import { useState } from 'react';
import { Page } from '../../components/Layouts';
import { Badge, Carte, Lien, Recherche, Selection, Tableau } from '../../components/ui';
import { useCandidat } from '../../context/StoreContext';
import { STATUTS } from '../../data/constantes';
import { correspond, formatDate } from '../../lib/format';

export default function MesCandidatures() {
  const { mesCandidatures, offreDe } = useCandidat();
  const [q, setQ] = useState('');
  const [statut, setStatut] = useState('');
  const lignes = mesCandidatures
    .map((c) => ({ ...c, offre: offreDe(c.offreId) }))
    .filter((c) => (!statut || c.statut === statut) && correspond(q, c.offre.titre, c.offre.entreprise));

  return (
    <Page titre="Mes candidatures">
      <Carte className="p-4 flex flex-col sm:flex-row sm:items-center justify-between gap-3">
        <Recherche valeur={q} onChange={setQ} label="Rechercher une candidature" placeholder="Rechercher par offre ou entreprise..." className="flex-1 max-w-md" />
        <Selection aria-label="Filtrer par statut" vide="Tous les statuts" options={STATUTS} value={statut} onChange={setStatut} className="sm:!w-auto" />
      </Carte>
      <Tableau
        vide={mesCandidatures.length ? 'Aucune candidature ne correspond à votre recherche' : "Vous n'avez pas encore postulé"}
        lignes={lignes}
        colonnes={[
          { titre: "Intitulé de l'offre", classe: 'text-on-surface', rendu: (c) => c.offre.titre },
          { titre: 'Entreprise', rendu: (c) => c.offre.entreprise },
          { titre: 'Date de soumission', classe: 'text-text-muted tabular-nums', rendu: (c) => formatDate(c.date) },
          { titre: 'Statut', rendu: (c) => <Badge>{c.statut}</Badge> },
          { titre: 'Action', droite: true, rendu: (c) => <Lien to={`/candidat/candidatures/${c.id}`}>Voir détails</Lien> },
        ]}
      />
    </Page>
  );
}
