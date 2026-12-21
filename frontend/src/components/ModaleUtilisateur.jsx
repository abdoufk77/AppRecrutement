import { useState } from 'react';
import { useStore } from '../context/StoreContext';
import { ROLES } from '../data/constantes';
import { Bouton, Champ, lireFormulaire, Modale, Saisie, Selection } from './ui';

/** Création d'un compte, ou modification si `compte` est fourni. */
export default function ModaleUtilisateur({ compte, onFermer }) {
  const { utilisateur, utilisateurs, ajouterUtilisateur, modifierUtilisateur, notifier } = useStore();
  const [erreur, setErreur] = useState(null);
  const soiMeme = compte?.id === utilisateur.id;

  const soumettre = async (e) => {
    e.preventDefault();
    const infos = lireFormulaire(e.currentTarget);
    if (utilisateurs.some((u) => u.id !== compte?.id && u.email.toLowerCase() === infos.email.toLowerCase())) {
      setErreur('Cette adresse est déjà utilisée.');
      return;
    }
    const ok = compte ? await modifierUtilisateur(compte.id, infos) : await ajouterUtilisateur(infos);
    if (ok) notifier(compte ? 'Compte mis à jour' : 'Compte créé');
    onFermer();
  };

  return (
    <Modale titre={compte ? "Modifier l'utilisateur" : 'Ajouter un utilisateur'} onFermer={onFermer}>
      <form onSubmit={soumettre} className="flex flex-col gap-4">
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
          <Champ label="Prénom"><Saisie name="prenom" required defaultValue={compte?.prenom} /></Champ>
          <Champ label="Nom"><Saisie name="nom" required defaultValue={compte?.nom} /></Champ>
        </div>
        <Champ label="Adresse e-mail" erreur={erreur}><Saisie type="email" name="email" required defaultValue={compte?.email} /></Champ>
        <Champ label="Rôle"><Selection name="role" options={Object.entries(ROLES)} defaultValue={compte?.role ?? 'recruteur'} disabled={soiMeme || Boolean(compte)} /></Champ>
        {!compte && (
          <Champ label="Mot de passe temporaire"><Saisie type="text" name="motDePasse" required minLength={8} autoComplete="off" placeholder="8 caractères minimum, à changer à la première connexion" /></Champ>
        )}
        {!compte && <Champ label="Entreprise (recruteurs)"><Saisie name="entreprise" placeholder="Ex. AtlasTech Solutions" /></Champ>}
        <div className="flex justify-end gap-3 pt-2">
          <Bouton variante="secondaire" onClick={onFermer}>Annuler</Bouton>
          <Bouton type="submit">{compte ? 'Enregistrer' : 'Créer le compte'}</Bouton>
        </div>
      </form>
    </Modale>
  );
}
