import { useState } from 'react';
import { Link } from 'react-router-dom';
import { ArrowLeft, CircleCheck, Mail } from 'lucide-react';
import { LayoutAuth } from '../../components/Layouts';
import { Alerte, Bouton, Champ, Saisie } from '../../components/ui';

export default function MotDePasseOublie() {
  const [envoye, setEnvoye] = useState(false);
  return (
    <LayoutAuth
      titre="Mot de passe oublié"
      intro="Saisissez l'adresse e-mail associée à votre compte pour recevoir un lien de réinitialisation."
      lien={{ to: '/connexion', label: 'Connexion' }}
    >
      {envoye && (
        <div className="mb-6">
          <Alerte ton="succes" icone={CircleCheck} titre="E-mail envoyé" role="status">
            Si un compte correspond à cette adresse, un lien de réinitialisation vient d'y être envoyé.
          </Alerte>
        </div>
      )}
      {/* À relier à votre service d'envoi : aucun e-mail ne part en démonstration. */}
      <form onSubmit={(e) => { e.preventDefault(); setEnvoye(true); }} className="flex flex-col gap-5">
        <Champ label="Adresse e-mail">
          <Saisie type="email" name="email" required icone={Mail} autoComplete="email" placeholder="salma.bennani@etu.um5.ac.ma" />
        </Champ>
        <Bouton type="submit" taille="lg" className="w-full">Envoyer le lien de réinitialisation</Bouton>
      </form>
      <p className="mt-6 pt-5 border-t border-outline text-center">
        <Link to="/connexion" className="inline-flex items-center gap-1.5 text-label-md text-primary hover:underline">
          <ArrowLeft className="w-4 h-4" aria-hidden="true" />Retour à la connexion
        </Link>
      </p>
    </LayoutAuth>
  );
}
