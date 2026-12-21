import { useState } from 'react';
import { Check, Minus, ShieldCheck } from 'lucide-react';
import { Page } from '../../components/Layouts';
import { Badge, Bouton, Carte, Champ, lireFormulaire, Modale, Saisie, Selection, Tableau } from '../../components/ui';
import { useStore } from '../../context/StoreContext';
import { ROLES } from '../../data/constantes';

const CARTES = [
  ['ROLE_CANDIDATE', 'primaire', 'Candidat', 'Gère son profil, dépose son CV PDF, consulte les offres et suit ses candidatures.'],
  ['ROLE_RECRUTEUR', 'info', 'Recruteur', "Publie des offres, examine les candidatures assignées et consulte l'analyse IA."],
  ['ROLE_ADMIN', 'neutre', 'Administrateur', 'Gère les utilisateurs, attribue les rôles Keycloak et supervise toutes les offres.'],
];
const PERMISSIONS = [
  { id: 1, nom: 'Consulter les offres et postuler', candidat: true },
  { id: 2, nom: 'Créer et gérer ses offres assignées', recruteur: true, admin: true },
  { id: 3, nom: "Consulter l'analyse IA et évaluer les candidatures", recruteur: true },
  { id: 4, nom: 'Gérer les comptes utilisateurs et attribuer les rôles', admin: true },
];
const Droit = ({ oui }) =>
  oui ? <Check aria-label="Autorisé" className="w-4 h-4 mx-auto text-success" /> : <Minus aria-label="Non autorisé" className="w-4 h-4 mx-auto text-text-muted" />;

export default function Roles() {
  const { utilisateur, utilisateurs, modifierUtilisateur, notifier } = useStore();
  const [ouverte, setOuverte] = useState(false);
  const [erreur, setErreur] = useState(null);

  const attribuer = async (e) => {
    e.preventDefault();
    const { email, role } = lireFormulaire(e.currentTarget);
    const u = utilisateurs.find((x) => x.email.toLowerCase() === email.toLowerCase());
    if (!u) return setErreur('Aucun compte ne correspond à cette adresse.');
    if (u.id === utilisateur.id) return setErreur('Vous ne pouvez pas modifier votre propre rôle.');
    if (await modifierUtilisateur(u.id, { role })) notifier(`Rôle « ${ROLES[role]} » attribué à ${u.prenom} ${u.nom}`);
    return setOuverte(false);
  };

  return (
    <Page titre="Rôles et permissions" largeur="6xl">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h2 className="text-headline-md text-on-surface">Contrôle d'accès basé sur les rôles (RBAC Keycloak)</h2>
          <p className="text-body-md text-text-secondary">Attribuez les rôles système et consultez la matrice des permissions.</p>
        </div>
        <Bouton taille="lg" icone={ShieldCheck} onClick={() => { setErreur(null); setOuverte(true); }}>Attribuer un rôle</Bouton>
      </div>
      <section className="grid grid-cols-1 md:grid-cols-3 gap-4">
        {CARTES.map(([code, ton, titre, texte]) => (
          <Carte as="article" key={code} className="p-5 flex flex-col items-start gap-2">
            <Badge ton={ton}>{code}</Badge>
            <h3 className="text-title-md text-on-surface">{titre}</h3>
            <p className="text-body-sm text-text-secondary">{texte}</p>
          </Carte>
        ))}
      </section>
      <Tableau
        lignes={PERMISSIONS}
        colonnes={[
          { titre: 'Permission', classe: 'text-on-surface', rendu: (p) => p.nom },
          ...Object.entries(ROLES).map(([role, titre]) => ({ titre, centre: true, rendu: (p) => <Droit oui={p[role]} /> })),
        ]}
      />
      {ouverte && (
        <Modale titre="Attribuer un rôle" onFermer={() => setOuverte(false)}>
          <form onSubmit={attribuer} className="flex flex-col gap-4">
            <Champ label="Adresse e-mail du compte" erreur={erreur}><Saisie type="email" name="email" required list="comptes" autoComplete="off" /></Champ>
            <datalist id="comptes">{utilisateurs.map((u) => <option key={u.id} value={u.email}>{u.prenom} {u.nom}</option>)}</datalist>
            <Champ label="Rôle"><Selection name="role" options={Object.entries(ROLES)} /></Champ>
            <div className="flex justify-end gap-3 pt-2">
              <Bouton variante="secondaire" onClick={() => setOuverte(false)}>Annuler</Bouton>
              <Bouton type="submit">Attribuer</Bouton>
            </div>
          </form>
        </Modale>
      )}
    </Page>
  );
}
