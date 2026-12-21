import { useState } from 'react';
import { Pen, Trash2, UserCheck, UserPlus, UserX } from 'lucide-react';
import { Page } from '../../components/Layouts';
import ModaleUtilisateur from '../../components/ModaleUtilisateur';
import { Badge, Bouton, BoutonIcone, Carte, Confirmation, Recherche, Selection, Tableau } from '../../components/ui';
import { useStore } from '../../context/StoreContext';
import { ROLES } from '../../data/constantes';
import { correspond, formatDate, nomComplet } from '../../lib/format';

export default function Utilisateurs() {
  const { utilisateur, utilisateurs, modifierUtilisateur, supprimerUtilisateur, notifier } = useStore();
  const [q, setQ] = useState('');
  const [role, setRole] = useState('');
  const [edition, setEdition] = useState(null); // null | { compte?: utilisateur }
  const [aSupprimer, setASupprimer] = useState(null);
  const lignes = utilisateurs.filter((u) => (!role || u.role === role) && correspond(q, nomComplet(u), u.email));

  const basculer = async (u) => {
    if (await modifierUtilisateur(u.id, { actif: !u.actif })) notifier(u.actif ? 'Compte désactivé' : 'Compte activé');
  };

  return (
    <Page titre="Utilisateurs">
      <Carte className="p-4 flex flex-col md:flex-row md:items-center justify-between gap-3">
        <div className="flex flex-1 flex-col sm:flex-row gap-3">
          <Recherche valeur={q} onChange={setQ} label="Rechercher un utilisateur" placeholder="Rechercher par nom ou e-mail..." className="flex-1 max-w-md" />
          <Selection aria-label="Filtrer par rôle" vide="Tous les rôles" options={Object.entries(ROLES)} value={role} onChange={setRole} className="sm:!w-auto" />
        </div>
        <Bouton taille="lg" icone={UserPlus} onClick={() => setEdition({})}>Ajouter un utilisateur</Bouton>
      </Carte>
      <Tableau
        key={`${q}|${role}`}
        parPage={10}
        vide="Aucun utilisateur ne correspond à votre recherche"
        lignes={lignes}
        colonnes={[
          { titre: 'Nom', classe: 'text-on-surface', rendu: nomComplet },
          { titre: 'E-mail', rendu: (u) => u.email },
          { titre: 'Rôle', rendu: (u) => <Badge>{ROLES[u.role]}</Badge> },
          { titre: 'Statut', rendu: (u) => <Badge>{u.actif ? 'Actif' : 'Désactivé'}</Badge> },
          { titre: 'Inscription', classe: 'text-text-muted tabular-nums', rendu: (u) => formatDate(u.inscription) },
          {
            titre: 'Actions', droite: true,
            rendu: (u) => {
              const soiMeme = u.id === utilisateur.id;
              return (
                <div className="inline-flex items-center gap-2">
                  <BoutonIcone icone={Pen} label="Modifier l'utilisateur" onClick={() => setEdition({ compte: u })} />
                  <BoutonIcone ton={u.actif ? 'alerte' : 'succes'} icone={u.actif ? UserX : UserCheck} label={u.actif ? 'Désactiver le compte' : 'Activer le compte'} disabled={soiMeme} onClick={() => basculer(u)} />
                  <BoutonIcone ton="erreur" icone={Trash2} label="Supprimer l'utilisateur" disabled={soiMeme} onClick={() => setASupprimer(u)} />
                </div>
              );
            },
          },
        ]}
      />
      {edition && <ModaleUtilisateur compte={edition.compte} onFermer={() => setEdition(null)} />}
      {aSupprimer && (
        <Confirmation danger titre="Supprimer ce compte ?" onFermer={() => setASupprimer(null)} onConfirmer={async () => { if (await supprimerUtilisateur(aSupprimer.id)) notifier('Compte supprimé'); }}>
          Cette action révoquera définitivement l'accès Keycloak de {nomComplet(aSupprimer)} et supprimera ses candidatures.
        </Confirmation>
      )}
    </Page>
  );
}
