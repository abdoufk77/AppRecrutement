import { useState } from 'react';
import { Link, useLocation, useNavigate, useParams } from 'react-router-dom';
import { Building2, CircleAlert, Eye, EyeOff, GraduationCap, Lock, Mail } from 'lucide-react';
import { LayoutAuth } from '../../components/Layouts';
import { Alerte, Bouton, Champ, lireFormulaire, Saisie } from '../../components/ui';
import { useStore } from '../../context/StoreContext';
import { ACCUEIL_ROLE } from '../../data/constantes';

const ESPACES = {
  candidat: {
    label: 'Candidat',
    icone: GraduationCap,
    intro: 'Accédez à vos candidatures, à votre CV et aux offres de stage et d’emploi.',
    email: 'salma.bennani@etu.um5.ac.ma',
    demo: [['salma', 'Candidat']],
  },
  recruteur: {
    label: 'Recruteur',
    icone: Building2,
    intro: 'Accédez à vos offres et aux candidatures qui vous sont assignées.',
    email: 'nadia.benali@atlastech.ma',
    demo: [['nadia', 'Recruteur'], ['karim', 'Administrateur']],
  },
};

export default function Connexion() {
  const { utilisateurs, utilisateurDe, ouvrirSession, reinitialiser, notifier } = useStore();
  const navigate = useNavigate();
  const { state } = useLocation();
  const retour = state?.retour;
  const { espace: demande } = useParams();
  const espace = ESPACES[demande] ? demande : /^\/(recruteur|admin)/.test(retour ?? '') ? 'recruteur' : 'candidat';
  const infos = ESPACES[espace];
  const [visible, setVisible] = useState(false);
  const [erreur, setErreur] = useState(null);

  const entrer = (u) => {
    ouvrirSession(u.id);
    const accueil = ACCUEIL_ROLE[u.role];
    const commun = ['/notifications', '/parametres'].includes(retour);
    navigate(retour && (commun || retour.startsWith(accueil)) ? retour : accueil, { replace: true });
  };

  // Démonstration : seul l'e-mail est vérifié. Remplacez par l'authentification Keycloak.
  const soumettre = (e) => {
    e.preventDefault();
    const { email } = lireFormulaire(e.currentTarget);
    const u = utilisateurs.find((x) => x.email.toLowerCase() === email.toLowerCase());
    if (!u) setErreur('Aucun compte ne correspond à cette adresse e-mail.');
    else if (!u.actif) setErreur('Ce compte est désactivé. Contactez un administrateur.');
    else if (espace === 'candidat' && u.role !== 'candidat') setErreur('Ce compte est un compte professionnel. Choisissez « Recruteur ».');
    else if (espace === 'recruteur' && u.role === 'candidat') setErreur('Ce compte est un compte candidat. Choisissez « Candidat ».');
    else entrer(u);
  };

  return (
    <LayoutAuth
      titre={`Connexion ${infos.label.toLowerCase()}`}
      intro={infos.intro}
      apres={
        <>
          <section className="mt-4 p-4 rounded border border-dashed border-outline-strong flex flex-col gap-3">
            <div>
              <h2 className="text-label-md text-on-surface">Comptes de démonstration</h2>
              <p className="text-body-sm text-text-secondary">Sans serveur connecté, le mot de passe n'est pas vérifié.</p>
            </div>
            <div className="flex flex-wrap gap-2">
              {infos.demo.map(([id, label]) => (
                <Bouton key={id} variante="secondaire" taille="sm" disabled={!utilisateurDe(id)?.actif} onClick={() => entrer(utilisateurDe(id))}>{label}</Bouton>
              ))}
            </div>
            <button type="button" className="self-start rounded text-label-sm text-primary hover:underline" onClick={() => { reinitialiser(); notifier('Données de démonstration réinitialisées'); }}>
              Réinitialiser les données
            </button>
          </section>
          <p className="text-body-sm text-text-muted text-center mt-4">Authentification sécurisée via Keycloak.</p>
        </>
      }
    >
      <nav aria-label="Type de compte" className="grid grid-cols-2 gap-1 p-1 mb-6 rounded bg-surface-muted">
        {Object.entries(ESPACES).map(([cle, { label, icone: Icone }]) => (
          <Link
            key={cle}
            to={`/connexion/${cle}`}
            state={state}
            replace
            aria-current={cle === espace ? 'page' : undefined}
            onClick={() => setErreur(null)}
            className={`flex items-center justify-center gap-2 px-3 py-2 rounded text-label-lg ${cle === espace ? 'bg-surface text-primary shadow-sm' : 'text-text-secondary hover:text-on-surface'}`}
          >
            <Icone className="w-4 h-4" aria-hidden="true" />
            {label}
          </Link>
        ))}
      </nav>
      <form key={espace} onSubmit={soumettre} className="flex flex-col gap-5">
        {erreur && <Alerte ton="erreur" icone={CircleAlert} role="alert">{erreur}</Alerte>}
        <Champ label="Adresse e-mail">
          <Saisie type="email" name="email" required icone={Mail} autoComplete="email" placeholder={infos.email} />
        </Champ>
        <div className="flex flex-col gap-1.5">
          <div className="flex items-center justify-between">
            <label htmlFor="mdp" className="text-label-md text-on-surface">Mot de passe</label>
            <Link to="/mot-de-passe-oublie" className="text-label-sm text-primary hover:underline">Mot de passe oublié ?</Link>
          </div>
          <div className="relative flex items-center">
            <Saisie id="mdp" type={visible ? 'text' : 'password'} name="motDePasse" required icone={Lock} autoComplete="current-password" placeholder="••••••••" className="w-full" />
            <button type="button" aria-label={visible ? 'Masquer le mot de passe' : 'Afficher le mot de passe'} onClick={() => setVisible(!visible)} className="absolute right-2.5 p-1 bg-surface text-text-muted hover:text-on-surface rounded">
              {visible ? <EyeOff className="w-4 h-4" /> : <Eye className="w-4 h-4" />}
            </button>
          </div>
        </div>
        <label className="inline-flex items-center gap-2 cursor-pointer">
          <input type="checkbox" name="memoriser" className="w-4 h-4 rounded-sm border-outline-strong text-primary focus:ring-primary" />
          <span className="text-body-md text-text-secondary">Se souvenir de moi</span>
        </label>
        <Bouton type="submit" taille="lg" className="w-full">Se connecter</Bouton>
      </form>
      <p className="mt-6 pt-5 border-t border-outline text-center text-body-sm text-text-secondary">
        {espace === 'candidat' ? (
          <>Pas encore de compte ? <Link to="/inscription" className="text-primary hover:underline">Créer un compte candidat</Link></>
        ) : (
          <>Pas encore de compte recruteur ? <Link to="/contact" className="text-primary hover:underline">Contactez-nous</Link></>
        )}
      </p>
    </LayoutAuth>
  );
}
