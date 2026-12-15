import { useState } from 'react';
import { LogOut } from 'lucide-react';
import { Page } from '../../components/Layouts';
import { Bouton, Carte, Champ, lireFormulaire, Saisie } from '../../components/ui';
import { useStore } from '../../context/StoreContext';

const PREFERENCES = [
  ['statuts', 'Changements de statut de candidature', "Recevoir un e-mail dès qu'un recruteur met à jour votre dossier."],
  ['recommandations', 'Offres de stage PFE recommandées', 'Alertes hebdomadaires correspondant à vos compétences.'],
];

export default function Parametres() {
  const { utilisateur, utilisateurs, profilDe, modifierUtilisateur, majProfil, deconnexion, notifier } = useStore();
  const [erreurs, setErreurs] = useState({});
  const { preferences } = profilDe(utilisateur.id);

  const enregistrer = (e) => {
    e.preventDefault();
    const infos = lireFormulaire(e.currentTarget);
    const pris = utilisateurs.some((u) => u.id !== utilisateur.id && u.email.toLowerCase() === infos.email.toLowerCase());
    setErreurs({ email: pris ? 'Cette adresse est déjà utilisée.' : null });
    if (pris) return;
    modifierUtilisateur(utilisateur.id, infos);
    notifier('Informations enregistrées');
  };

  // À relier à Keycloak : aucun mot de passe n'est enregistré dans cette démonstration.
  const changerMotDePasse = (e) => {
    e.preventDefault();
    const { nouveau, confirmation } = lireFormulaire(e.currentTarget);
    const different = nouveau !== confirmation;
    setErreurs({ mdp: different ? 'Les mots de passe ne correspondent pas.' : null });
    if (different) return;
    e.currentTarget.reset();
    notifier('Démonstration : mot de passe non enregistré');
  };

  return (
    <Page titre="Paramètres" largeur="4xl">
      <Carte className="p-6 flex flex-col gap-5">
        <h2 className="text-title-lg text-on-surface">Informations du compte</h2>
        <form onSubmit={enregistrer} className="grid grid-cols-1 sm:grid-cols-2 gap-4">
          <Champ label="Prénom"><Saisie name="prenom" required defaultValue={utilisateur.prenom} /></Champ>
          <Champ label="Nom"><Saisie name="nom" required defaultValue={utilisateur.nom} /></Champ>
          <Champ label="Adresse e-mail" erreur={erreurs.email} className="sm:col-span-2"><Saisie type="email" name="email" required defaultValue={utilisateur.email} /></Champ>
          <div className="sm:col-span-2 flex justify-end"><Bouton type="submit">Enregistrer</Bouton></div>
        </form>
      </Carte>

      <Carte className="p-6 flex flex-col gap-5">
        <div>
          <h2 className="text-title-lg text-on-surface">Sécurité et mot de passe</h2>
          <p className="text-body-sm text-text-secondary">Mettez à jour votre mot de passe Keycloak.</p>
        </div>
        <form onSubmit={changerMotDePasse} className="flex flex-col gap-4 max-w-md">
          <Champ label="Mot de passe actuel"><Saisie type="password" name="actuel" required autoComplete="current-password" placeholder="••••••••" /></Champ>
          <Champ label="Nouveau mot de passe"><Saisie type="password" name="nouveau" required minLength={8} autoComplete="new-password" placeholder="Minimum 8 caractères" /></Champ>
          <Champ label="Confirmer le nouveau mot de passe" erreur={erreurs.mdp}><Saisie type="password" name="confirmation" required autoComplete="new-password" placeholder="Répétez le mot de passe" /></Champ>
          <div><Bouton type="submit" variante="secondaire">Mettre à jour le mot de passe</Bouton></div>
        </form>
      </Carte>

      {utilisateur.role === 'candidat' && (
        <Carte className="p-6 flex flex-col gap-4">
          <h2 className="text-title-lg text-on-surface">Préférences de notification</h2>
          <div className="divide-y divide-outline">
            {PREFERENCES.map(([cle, titre, texte]) => (
              <label key={cle} className="flex items-center justify-between gap-4 cursor-pointer py-3">
                <span>
                  <span className="text-label-md text-on-surface block">{titre}</span>
                  <span className="text-body-sm text-text-secondary">{texte}</span>
                </span>
                <input
                  type="checkbox" checked={preferences[cle]}
                  onChange={(e) => majProfil(utilisateur.id, { preferences: { ...preferences, [cle]: e.target.checked } })}
                  className="w-4 h-4 shrink-0 rounded-sm border-outline-strong text-primary focus:ring-primary"
                />
              </label>
            ))}
          </div>
        </Carte>
      )}

      <Carte className="p-6 flex flex-wrap items-center justify-between gap-4">
        <div>
          <h2 className="text-title-md text-on-surface">Session active</h2>
          <p className="text-body-sm text-text-secondary">Déconnectez-vous de votre session RecruitAI sur cet appareil.</p>
        </div>
        <Bouton to="/connexion" variante="danger" icone={LogOut} onClick={deconnexion}>Se déconnecter</Bouton>
      </Carte>
    </Page>
  );
}
