import { Info, UserPlus } from 'lucide-react';
import { Link } from 'react-router-dom';
import { LayoutAuth } from '../../components/Layouts';
import { Alerte, Bouton } from '../../components/ui';
import { useStore } from '../../context/StoreContext';

/** L'inscription se fait sur la page Keycloak ; le profil candidat est créé à la première connexion. */
export default function Inscription() {
  const { inscription } = useStore();
  return (
    <LayoutAuth titre="Créer un compte candidat" intro="Inscrivez-vous pour déposer votre CV et postuler aux stages PFE et offres d'emploi.">
      <div className="flex flex-col gap-5">
        <Alerte icone={Info}>
          L'inscription publique est réservée aux candidats. Les comptes recruteurs et administrateurs sont attribués par un administrateur autorisé.
        </Alerte>
        <Bouton taille="lg" icone={UserPlus} className="w-full" onClick={inscription}>Créer mon compte</Bouton>
      </div>
      <p className="mt-6 pt-5 border-t border-outline text-center text-body-sm text-text-secondary">
        Déjà inscrit ? <Link to="/connexion" className="text-primary hover:underline">Se connecter</Link>
      </p>
    </LayoutAuth>
  );
}
