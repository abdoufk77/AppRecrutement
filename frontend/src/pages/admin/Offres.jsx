import { useState } from 'react';
import { Archive, Eye, Trash2 } from 'lucide-react';
import { Page } from '../../components/Layouts';
import { Badge, Bouton, BoutonIcone, Carte, Confirmation, Etiquettes, Modale, Recherche, Selection, Tableau } from '../../components/ui';
import { useStore } from '../../context/StoreContext';
import { correspond, formatDate, nomComplet } from '../../lib/format';

export default function Offres() {
  const { offres, utilisateurDe, nbCandidatures, modifierOffre, supprimerOffre, notifier } = useStore();
  const [q, setQ] = useState('');
  const [statut, setStatut] = useState('');
  const [apercu, setApercu] = useState(null);
  const [aSupprimer, setASupprimer] = useState(null);
  const recruteur = (o) => {
    const u = utilisateurDe(o.assignes[0]);
    return u ? `${nomComplet(u)} (${o.entreprise})` : o.entreprise;
  };
  const lignes = offres.filter(
    (o) => o.statut !== 'Brouillon' && (!statut || o.statut === statut) && correspond(q, o.titre, recruteur(o)),
  );

  return (
    <Page titre="Offres">
      <Carte className="p-4 flex flex-col sm:flex-row gap-3">
        <Recherche valeur={q} onChange={setQ} label="Rechercher une offre" placeholder="Rechercher par titre ou recruteur..." className="flex-1 max-w-md" />
        <Selection aria-label="Filtrer par statut" vide="Tous les statuts" options={['Publiée', 'Archivée']} value={statut} onChange={setStatut} className="sm:!w-auto" />
      </Carte>
      <Tableau
        key={`${q}|${statut}`}
        parPage={10}
        vide="Aucune offre ne correspond à votre recherche"
        lignes={lignes}
        colonnes={[
          { titre: "Intitulé de l'offre", classe: 'text-on-surface', rendu: (o) => o.titre },
          { titre: 'Recruteur responsable', rendu: recruteur },
          { titre: 'Publication', classe: 'text-text-muted tabular-nums', rendu: (o) => formatDate(o.publication) },
          { titre: 'Candidatures', classe: 'text-on-surface font-medium tabular-nums', rendu: nbCandidatures },
          { titre: 'Statut', rendu: (o) => <Badge>{o.statut}</Badge> },
          {
            titre: 'Actions', droite: true,
            rendu: (o) => (
              <div className="inline-flex items-center gap-2">
                <BoutonIcone icone={Eye} label="Voir l'offre" onClick={() => setApercu(o)} />
                {o.statut === 'Publiée' && (
                  <BoutonIcone icone={Archive} label="Archiver l'offre" onClick={async () => { if (await modifierOffre(o.id, { statut: 'Archivée' })) notifier('Offre archivée'); }} />
                )}
                <BoutonIcone ton="erreur" icone={Trash2} label="Supprimer l'offre" onClick={() => setASupprimer(o)} />
              </div>
            ),
          },
        ]}
      />
      {apercu && (
        <Modale large titre={apercu.titre} onFermer={() => setApercu(null)}>
          <div className="flex flex-wrap gap-2"><Badge>{apercu.contrat}</Badge><Badge>{apercu.domaine}</Badge><Badge>{apercu.statut}</Badge></div>
          <p className="text-body-sm text-text-secondary tabular-nums">{apercu.entreprise} • {apercu.ville} • {apercu.duree} • Limite : {formatDate(apercu.limite)}</p>
          <p className="text-body-md text-text-secondary whitespace-pre-line">{apercu.description}</p>
          <Etiquettes items={apercu.competences} />
          <div className="flex justify-end"><Bouton variante="secondaire" onClick={() => setApercu(null)}>Fermer</Bouton></div>
        </Modale>
      )}
      {aSupprimer && (
        <Confirmation danger titre="Supprimer cette offre ?" action="Confirmer la suppression" onFermer={() => setASupprimer(null)} onConfirmer={async () => { if (await supprimerOffre(aSupprimer.id)) notifier('Offre supprimée'); }}>
          Cette action est irréversible. « {aSupprimer.titre} » et ses candidatures seront définitivement supprimées.
        </Confirmation>
      )}
    </Page>
  );
}
