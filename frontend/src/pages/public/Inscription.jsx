import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { Info, Mail } from 'lucide-react';
import { LayoutAuth } from '../../components/Layouts';
import { Alerte, Bouton, Champ, lireFormulaire, Saisie } from '../../components/ui';
import { useStore } from '../../context/StoreContext';

export default function Inscription() {
  const { utilisateurs, inscrire } = useStore();
  const navigate = useNavigate();
  const [erreurs, setErreurs] = useState({});

  const soumettre = (e) => {
    e.preventDefault();
    const { prenom, nom, email, motDePasse, confirmation } = lireFormulaire(e.currentTarget);
    const trouvees = {};
    if (utilisateurs.some((u) => u.email.toLowerCase() === email.toLowerCase())) trouvees.email = 'Un compte existe déjà avec cette adresse.';
    if (motDePasse !== confirmation) trouvees.confirmation = 'Les mots de passe ne correspondent pas.';
    setErreurs(trouvees);
    if (Object.keys(trouvees).length) return;
    inscrire({ prenom, nom, email });
    navigate('/candidat', { replace: true });
  };

  return (
    <LayoutAuth large titre="Créer un compte candidat" intro="Inscrivez-vous pour déposer votre CV et postuler aux stages PFE et offres d'emploi.">
      <div className="mb-6">
        <Alerte icone={Info}>
          L'inscription publique est réservée aux candidats. Les comptes recruteurs et administrateurs sont attribués par un administrateur autorisé.
        </Alerte>
      </div>
      <form onSubmit={soumettre} className="flex flex-col gap-4">
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
          <Champ label="Prénom"><Saisie name="prenom" required autoComplete="given-name" placeholder="Salma" /></Champ>
          <Champ label="Nom"><Saisie name="nom" required autoComplete="family-name" placeholder="Bennani" /></Champ>
        </div>
        <Champ label="Adresse e-mail" erreur={erreurs.email}>
          <Saisie type="email" name="email" required icone={Mail} autoComplete="email" placeholder="salma.bennani@etu.um5.ac.ma" />
        </Champ>
        <Champ label="Mot de passe">
          <Saisie type="password" name="motDePasse" required minLength={8} autoComplete="new-password" placeholder="Minimum 8 caractères" />
        </Champ>
        <Champ label="Confirmer le mot de passe" erreur={erreurs.confirmation}>
          <Saisie type="password" name="confirmation" required autoComplete="new-password" placeholder="Répétez le mot de passe" />
        </Champ>
        <label className="flex items-start gap-2.5 cursor-pointer mt-1">
          <input type="checkbox" required className="w-4 h-4 mt-0.5 rounded-sm border-outline-strong text-primary focus:ring-primary" />
          <span className="text-body-sm text-text-secondary">
            J'accepte les <Link to="/conditions" target="_blank" className="text-primary hover:underline">conditions d'utilisation</Link> et la{' '}
            <Link to="/confidentialite" target="_blank" className="text-primary hover:underline">politique de confidentialité</Link> de RecruitAI.
          </span>
        </label>
        <Bouton type="submit" taille="lg" className="w-full mt-2">Créer mon compte</Bouton>
      </form>
      <p className="mt-6 pt-5 border-t border-outline text-center text-body-sm text-text-secondary">
        Vous avez déjà un compte ? <Link to="/connexion/candidat" className="text-primary hover:underline">Se connecter</Link>
      </p>
    </LayoutAuth>
  );
}
