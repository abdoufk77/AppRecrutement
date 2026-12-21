import { Briefcase, Building2, GraduationCap, UserCog, Users } from 'lucide-react';
import { Page } from '../../components/Layouts';
import { Badge, Carte, CarteLien, Lien, Statistiques, Tableau } from '../../components/ui';
import { useStore } from '../../context/StoreContext';
import { ROLES } from '../../data/constantes';
import { formatDate, nomComplet } from '../../lib/format';

export default function TableauDeBord() {
  const { utilisateurs, offres, estOuverte, utilisateurDe } = useStore();
  const compter = (role) => utilisateurs.filter((u) => u.role === role).length;
  const actives = offres.filter(estOuverte);
  return (
    <Page titre="Tableau de bord">
      <Statistiques
        items={[
          { libelle: 'Total utilisateurs', valeur: utilisateurs.length, icone: Users },
          { libelle: 'Candidats', valeur: compter('candidat'), icone: GraduationCap },
          { libelle: 'Recruteurs', valeur: compter('recruteur'), icone: Building2, ton: 'info' },
          { libelle: 'Offres actives', valeur: actives.length, icone: Briefcase, ton: 'succes' },
        ]}
      />
      <section aria-label="Accès rapides" className="grid grid-cols-1 md:grid-cols-2 gap-4">
        <CarteLien to="/admin/utilisateurs" icone={UserCog} titre="Gérer les utilisateurs" texte="Créer des comptes recruteur, activer ou désactiver des accès" />
        <CarteLien to="/admin/offres" icone={Briefcase} titre="Superviser les offres" texte="Consulter, archiver ou modérer toutes les offres publiées" />
      </section>
      <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start">
        <section className="lg:col-span-7 flex flex-col gap-4 min-w-0">
          <div className="flex items-center justify-between">
            <h2 className="text-headline-md text-on-surface">Comptes récents</h2>
            <Lien to="/admin/utilisateurs">Voir tous</Lien>
          </div>
          <Tableau
            lignes={[...utilisateurs].sort((a, b) => (b.inscription ?? "").localeCompare(a.inscription ?? "")).slice(0, 4)}
            colonnes={[
              { titre: 'Nom', classe: 'text-on-surface', rendu: nomComplet },
              { titre: 'Rôle', rendu: (u) => ROLES[u.role] },
              { titre: 'Inscription', classe: 'text-text-muted tabular-nums', rendu: (u) => formatDate(u.inscription) },
              { titre: 'Statut', rendu: (u) => <Badge>{u.actif ? 'Actif' : 'Désactivé'}</Badge> },
            ]}
          />
        </section>
        <section className="lg:col-span-5 flex flex-col gap-4">
          <div className="flex items-center justify-between">
            <h2 className="text-headline-md text-on-surface">Offres publiées récentes</h2>
            <Lien to="/admin/offres">Voir tout</Lien>
          </div>
          <Carte as="div" className="p-4 flex flex-col gap-3">
            {actives.slice(0, 3).map((o) => (
              <div key={o.id} className="p-3 rounded border border-outline bg-background">
                <p className="text-label-lg text-on-surface">{o.titre}</p>
                <p className="text-body-sm text-text-secondary">{[o.entreprise, o.assignes[0] && nomComplet(utilisateurDe(o.assignes[0]))].filter(Boolean).join(' • ')}</p>
              </div>
            ))}
          </Carte>
        </section>
      </div>
    </Page>
  );
}
