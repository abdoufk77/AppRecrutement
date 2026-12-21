import { useEffect } from 'react';
import { Link, useLocation, useNavigate, useParams, useSearchParams } from 'react-router-dom';
import { CircleAlert, KeyRound } from 'lucide-react';
import { LayoutAuth } from '../../components/Layouts';
import { Alerte, Bouton } from '../../components/ui';
import { estConnecte } from '../../auth/keycloak';
import { useStore } from '../../context/StoreContext';
import { ACCUEIL_ROLE } from '../../data/constantes';

/** La connexion se fait sur la page Keycloak (mot de passe, mot de passe oublié, double authentification…). */
export default function Connexion() {
  const { utilisateur, connexion, deconnexion } = useStore();
  const navigate = useNavigate();
  const { state } = useLocation();
  const retour = state?.retour;
  const { espace } = useParams();
  const [params] = useSearchParams();
  const refus = params.get('refus');
  // L'espace choisi dans le menu (candidat ou recruteur) doit correspondre au rôle du compte Keycloak.
  const ROLE_ESPACE = { candidat: 'candidat', recruteur: 'recruteur', admin: 'admin' };
  const NOM_ROLE = { candidat: 'candidat', recruteur: 'recruteur', admin: 'administrateur' };
  const incoherent = utilisateur && ROLE_ESPACE[espace] && utilisateur.role !== ROLE_ESPACE[espace];

  // Une fois revenu de Keycloak, on dirige l'utilisateur vers son espace (ou la page demandée).
  useEffect(() => {
    if (!utilisateur || incoherent) return;
    const accueil = ACCUEIL_ROLE[utilisateur.role];
    const commun = ['/notifications', '/parametres'].includes(retour);
    navigate(retour && (commun || retour.startsWith(accueil)) ? retour : accueil, { replace: true });
  }, [utilisateur, incoherent, retour, navigate]);

  // Compte du mauvais type pour l'espace choisi : on ferme la session Keycloak et on revient ici avec un message.
  useEffect(() => {
    if (incoherent) deconnexion(`/connexion/${espace}?refus=${utilisateur.role}`);
  }, [incoherent, espace, utilisateur, deconnexion]);

  const connecteSansProfilActif = estConnecte() && !utilisateur;

  return (
    <LayoutAuth
      titre="Connexion"
      intro="Connectez-vous avec votre compte pour accéder à votre espace candidat, recruteur ou administrateur."
      apres={<p className="text-body-sm text-text-muted text-center mt-4">Authentification sécurisée via Keycloak.</p>}
    >
      {incoherent ? (
        <p className="text-body-sm text-text-secondary" role="status">Ce compte n'a pas accès à cet espace, déconnexion…</p>
      ) : connecteSansProfilActif ? (
        <div className="flex flex-col gap-4">
          <Alerte ton="erreur" icone={CircleAlert} role="alert">
            Ce compte est désactivé. Contactez un administrateur.
          </Alerte>
          <Bouton variante="secondaire" onClick={deconnexion}>Se déconnecter</Bouton>
        </div>
      ) : (
        <div className="flex flex-col gap-5">
          {refus && NOM_ROLE[refus] && (
            <Alerte ton="erreur" icone={CircleAlert} role="alert">
              {`Accès refusé : ce compte est un compte ${NOM_ROLE[refus]} et ne peut pas se connecter à l'espace ${NOM_ROLE[espace] ?? espace}. Connectez-vous avec un compte ${NOM_ROLE[espace] ?? espace}, ou choisissez l'espace « ${NOM_ROLE[refus][0].toUpperCase()}${NOM_ROLE[refus].slice(1)} ».`}
            </Alerte>
          )}
          <Bouton taille="lg" icone={KeyRound} className="w-full" onClick={() => connexion(retour ?? (espace ? `/connexion/${espace}` : '/connexion'))}>
            Se connecter
          </Bouton>
          <p className="text-body-sm text-text-secondary">
            Les recruteurs et administrateurs reçoivent leurs identifiants d'un administrateur
            (un mot de passe temporaire est à changer à la première connexion).
          </p>
        </div>
      )}
      <p className="mt-6 pt-5 border-t border-outline text-center text-body-sm text-text-secondary">
        Pas encore de compte ? <Link to="/inscription" className="text-primary hover:underline">Créer un compte candidat</Link>
      </p>
    </LayoutAuth>
  );
}
