import { useState } from 'react';
import { Pencil, Plus, Trash2 } from 'lucide-react';
import ModaleEvenement from '../../components/ModaleEvenement';
import { Page } from '../../components/Layouts';
import { Badge, Bouton, BoutonIcone, Carte, Confirmation, Recherche, Selection, Tableau } from '../../components/ui';
import { TYPES_EVENEMENT } from '../../api/mappers';
import { useStore } from '../../context/StoreContext';
import { correspond, formatDateHeure, isoMaintenant } from '../../lib/format';

export default function Evenements() {
  const { evenements, supprimerEvenement, notifier } = useStore();
  const [q, setQ] = useState('');
  const [type, setType] = useState('');
  const [edition, setEdition] = useState(null); // null | { evenement?: ... }
  const [aSupprimer, setASupprimer] = useState(null);
  const maintenant = isoMaintenant();
  const lignes = [...evenements]
    .filter((e) => (!type || e.typeCode === type) && correspond(q, e.titre, e.organisateur, e.lieu))
    .sort((a, b) => b.date.localeCompare(a.date));

  return (
    <Page titre="Événements">
      <Carte className="p-4 flex flex-col sm:flex-row gap-3 sm:items-center">
        <Recherche valeur={q} onChange={setQ} label="Rechercher un événement" placeholder="Rechercher par titre, organisateur ou lieu..." className="flex-1 max-w-md" />
        <Selection aria-label="Filtrer par type" vide="Tous les types" options={TYPES_EVENEMENT} value={type} onChange={setType} className="sm:!w-auto" />
        <Bouton icone={Plus} className="sm:ml-auto" onClick={() => setEdition({})}>Ajouter un événement</Bouton>
      </Carte>
      <Tableau
        key={`${q}|${type}`}
        parPage={10}
        vide="Aucun événement ne correspond à votre recherche"
        lignes={lignes}
        colonnes={[
          { titre: 'Événement', classe: 'text-on-surface', rendu: (e) => e.titre },
          { titre: 'Type', rendu: (e) => <Badge>{e.type}</Badge> },
          { titre: 'Organisateur', rendu: (e) => e.organisateur },
          { titre: 'Date', classe: 'text-text-muted tabular-nums', rendu: (e) => formatDateHeure(e.date) },
          { titre: 'Lieu', rendu: (e) => e.lieu },
          { titre: 'État', rendu: (e) => <Badge ton={e.date < maintenant ? 'neutre' : 'succes'}>{e.date < maintenant ? 'Terminé' : 'À venir'}</Badge> },
          {
            titre: 'Actions', droite: true,
            rendu: (e) => (
              <div className="inline-flex items-center gap-2">
                <BoutonIcone icone={Pencil} label="Modifier l'événement" onClick={() => setEdition({ evenement: e })} />
                <BoutonIcone ton="erreur" icone={Trash2} label="Supprimer l'événement" onClick={() => setASupprimer(e)} />
              </div>
            ),
          },
        ]}
      />
      {edition && <ModaleEvenement evenement={edition.evenement} onFermer={() => setEdition(null)} />}
      {aSupprimer && (
        <Confirmation
          titre="Supprimer l'événement"
          danger
          action="Supprimer"
          onFermer={() => setASupprimer(null)}
          onConfirmer={async () => { if (await supprimerEvenement(aSupprimer.id)) notifier('Événement supprimé'); }}
        >
          Voulez-vous vraiment supprimer « {aSupprimer.titre} » ? Il disparaîtra aussi de la page publique des événements.
        </Confirmation>
      )}
    </Page>
  );
}
