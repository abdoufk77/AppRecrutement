import { useRef, useState } from 'react';
import { Link, NavLink, Outlet } from 'react-router-dom';
import { Building2, ChevronDown, GraduationCap, ShieldCheck } from 'lucide-react';
import { useStore } from '../context/StoreContext';
import { ACCUEIL_ROLE } from '../data/constantes';
import { useFermetureMenu } from '../lib/useFermetureMenu';
import { Logo } from './Layouts';
import { Bouton, IconeFond } from './ui';

const OPTIONS = [
  { to: '/connexion/candidat', icone: GraduationCap, titre: 'Candidat', texte: 'Postuler et suivre mes candidatures' },
  { to: '/connexion/recruteur', icone: Building2, titre: 'Recruteur', texte: 'Publier des offres et gérer les candidatures' },
  { to: '/connexion/admin', icone: ShieldCheck, titre: 'Administrateur', texte: 'Gérer les utilisateurs, offres et rôles' },
];

function MenuConnexion() {
  const [ouvert, setOuvert] = useState(false);
  const ref = useRef(null);
  useFermetureMenu(ref, ouvert, setOuvert);
  return (
    <div className="relative" ref={ref}>
      <Bouton variante="secondaire" className="max-sm:px-2.5" aria-expanded={ouvert} aria-controls="menu-connexion" onClick={() => setOuvert(!ouvert)}>
        Connexion
        <ChevronDown className={`w-4 h-4 -mr-1 text-text-muted transition-transform ${ouvert ? 'rotate-180' : ''}`} aria-hidden="true" />
      </Bouton>
      {ouvert && (
        <nav id="menu-connexion" aria-label="Choisir votre espace" className="absolute -right-24 sm:right-0 mt-2 w-72 p-2 bg-surface border border-outline rounded shadow-md z-30 animate-entree">
          {OPTIONS.map(({ to, icone, titre, texte }) => (
            <Link key={to} to={to} className="flex items-center gap-3 p-3 rounded hover:bg-surface-muted">
              <IconeFond icone={icone} />
              <span>
                <span className="block text-label-lg text-on-surface">{titre}</span>
                <span className="block text-body-sm text-text-secondary">{texte}</span>
              </span>
            </Link>
          ))}
        </nav>
      )}
    </div>
  );
}

/** En-tête et pied de page communs à l'accueil, À propos et Contact. */
export default function LayoutPublic({ children }) {
  const { utilisateur } = useStore();
  const lienNav = 'text-label-lg text-text-secondary hover:text-on-surface';
  const lienPage = ({ isActive }) => (isActive ? 'text-label-lg text-primary' : lienNav);
  const lienPied = 'text-body-sm text-text-secondary hover:text-on-surface';
  return (
    <div className="min-h-screen flex flex-col">
      <header className="bg-surface border-b border-outline sticky top-0 z-20">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 h-16 flex items-center justify-between gap-2 sm:gap-4">
          <Logo />
          <nav aria-label="Navigation principale" className="hidden md:flex items-center gap-6">
            <NavLink to="/offres" className={lienPage}>Offres</NavLink>
            <NavLink to="/evenements" className={lienPage}>Événements</NavLink>
            <NavLink to="/a-propos" className={lienPage}>À propos</NavLink>
            <NavLink to="/contact" className={lienPage}>Contact</NavLink>
          </nav>
          <div className="flex items-center gap-2 sm:gap-3">
            {utilisateur ? (
              <Bouton to={ACCUEIL_ROLE[utilisateur.role]} taille="lg">Mon espace</Bouton>
            ) : (
              <>
                <MenuConnexion />
                <Bouton to="/inscription" className="max-sm:px-2.5">Inscription</Bouton>
              </>
            )}
          </div>
        </div>
      </header>

      <main className="flex-1">{children}</main>

      <footer className="bg-surface border-t border-outline">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 py-6 flex flex-col lg:flex-row items-center justify-between gap-4">
          <p className="text-body-sm text-text-muted text-center lg:text-left">© 2026 RecruitAI — Plateforme de recrutement académique et professionnel.</p>
          <div className="flex flex-wrap justify-center items-center gap-x-6 gap-y-2">
            <Link to="/a-propos" className={lienPied}>À propos</Link>
            <Link to="/contact" className={lienPied}>Contact</Link>
            <Link to="/conditions" className={lienPied}>Conditions d'utilisation</Link>
            <Link to="/confidentialite" className={lienPied}>Confidentialité</Link>
            <Link to={utilisateur?.role === 'recruteur' ? '/recruteur' : '/connexion/recruteur'} className={lienPied}>Espace recruteur</Link>
          </div>
        </div>
      </footer>
    </div>
  );
}

/** Pages publiques (offres, événements) : accessibles sans connexion, dans l'habillage du site. */
export function EspacePublic() {
  return (
    <LayoutPublic>
      <Outlet context={null} />
    </LayoutPublic>
  );
}
