import { useState } from 'react';
import { Archive, Eye, Pen, Plus, Trash2 } from 'lucide-react';
import { Page } from '../../components/Layouts';
import { Badge, Bouton, BoutonIcone, Carte, Confirmation, Recherche, Selection, Tableau } from '../../components/ui';
import { useRecruteur } from '../../context/StoreContext';
import { correspond, formatDate } from '../../lib/format';

export default function MesOffres() {
  const { mesOffres, nbCandidatures, modifierOffre, supprimerOffre, notifier } = useRecruteur();
  const [q, setQ] = useState('');
  const [statut, setStatut] = useState('');
  const [aSupprimer, setASupprimer] = useState(null);
  const lignes = mesOffres.filter((o) => (!statut || o.statut === statut) && correspond(q, o.titre));

  return (
    <Page titre="Mes offres">
      <Carte className="p-4 flex flex-col md:flex-row md:items-center justify-between gap-3">
        <div className="flex flex-1 flex-col sm:flex-row gap-3">
          <Recherche valeur={q} onChange={setQ} label="Rechercher une offre" placeholder="Rechercher par intitulé..." className="flex-1 max-w-md" />
          <Selection aria-label="Filtrer par statut" vide="Tous les statuts" options={['Publiée', 'Brouillon', 'Archivée']} value={statut} onChange={setStatut} className="sm:!w-auto" />
        </div>
        <Bouton to="/recruteur/offres/nouvelle" taille="lg" icone={Plus}>Créer une offre</Bouton>
      </Carte>
      <Tableau
        vide={mesOffres.length ? 'Aucune offre ne correspond à votre recherche' : "Vous n'avez pas encore créé d'offre"}
        parPage={10}
        lignes={lignes}
        colonnes={[
          { titre: "Intitulé de l'offre", classe: 'text-on-surface', rendu: (o) => o.titre },
          { titre: 'Publication', classe: 'text-text-muted tabular-nums', rendu: (o) => formatDate(o.publication) },
          { titre: 'Date limite', classe: 'text-text-muted tabular-nums', rendu: (o) => formatDate(o.limite) },
          { titre: 'Candidatures', classe: 'text-on-surface font-medium tabular-nums', rendu: nbCandidatures },
          { titre: 'Statut', rendu: (o) => <Badge>{o.statut}</Badge> },
          {
            titre: 'Actions', droite: true,
            rendu: (o) => (
              <div className="inline-flex items-center gap-2">
                {o.statut !== 'Brouillon' && <BoutonIcone to={`/recruteur/candidatures?offre=${o.id}`} icone={Eye} label="Voir les candidatures" />}
                {o.statut !== 'Archivée' && <BoutonIcone to={`/recruteur/offres/${o.id}/modifier`} icone={Pen} label="Modifier l'offre" />}
                {o.statut === 'Publiée' && (
                  <BoutonIcone icone={Archive} label="Archiver l'offre" onClick={async () => { if (await modifierOffre(o.id, { statut: 'Archivée' })) notifier('Offre archivée'); }} />
                )}
                <BoutonIcone ton="erreur" icone={Trash2} label="Supprimer l'offre" onClick={() => setASupprimer(o)} />
              </div>
            ),
          },
        ]}
      />
      {aSupprimer && (
        <Confirmation danger titre="Supprimer cette offre ?" action="Confirmer la suppression" onFermer={() => setASupprimer(null)} onConfirmer={async () => { if (await supprimerOffre(aSupprimer.id)) notifier('Offre supprimée'); }}>
          Cette action est irréversible. « {aSupprimer.titre} » et ses candidatures seront définitivement supprimées.
        </Confirmation>
      )}
    </Page>
  );
}
