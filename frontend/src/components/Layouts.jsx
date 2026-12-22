import { useEffect, useRef, useState } from 'react';
import { Link, Navigate, NavLink, Outlet, useLocation, useOutletContext } from 'react-router-dom';
import {
  Bell, Briefcase, Calendar, ChevronDown, FileCheck, FileText, LayoutDashboard, LogOut, Menu, Settings, Shield, Sparkles, User, Users, X,
} from 'lucide-react';
import { useFermetureMenu } from '../lib/useFermetureMenu';
import { useAnalyseCv, useStore } from '../context/StoreContext';
import { ACCUEIL_ROLE } from '../data/constantes';
import { initiales, nomComplet } from '../lib/format';

const PARAMETRES = { to: '/parametres', label: 'Paramètres', icone: Settings };
const NAVIGATION = {
  candidat: {
    badge: 'Candidat',
    liens: [
      { to: '/candidat', label: 'Tableau de bord', icone: LayoutDashboard, end: true },
      { to: '/candidat/offres', label: 'Offres', icone: Briefcase },
      { to: '/candidat/candidatures', label: 'Mes candidatures', icone: FileCheck },
      { to: '/candidat/profil', label: 'Mon profil', icone: User },
      { to: '/candidat/cv', label: 'Mon CV', icone: FileText },
      { to: '/candidat/assistant', label: 'Assistant IA', icone: Sparkles },
      { to: '/candidat/evenements', label: 'Événements', icone: Calendar },
      PARAMETRES,
    ],
  },
  recruteur: {
    badge: 'Recruteur',
    liens: [
      { to: '/recruteur', label: 'Tableau de bord', icone: LayoutDashboard, end: true },
      { to: '/recruteur/offres', label: 'Mes offres', icone: Briefcase },
      { to: '/recruteur/candidatures', label: 'Candidatures', icone: Users },
      { to: '/recruteur/assistant', label: 'Assistant IA recruteur', icone: Sparkles },
      PARAMETRES,
    ],
  },
  admin: {
    badge: 'Admin',
    liens: [
      { to: '/admin', label: 'Tableau de bord', icone: LayoutDashboard, end: true },
      { to: '/admin/utilisateurs', label: 'Utilisateurs', icone: Users },
      { to: '/admin/offres', label: 'Offres', icone: Briefcase },
      { to: '/admin/evenements', label: 'Événements', icone: Calendar },
      { to: '/admin/roles', label: 'Rôles et permissions', icone: Shield },
      PARAMETRES,
    ],
  },
};

export function Logo() {
  return (
    <Link to="/" className="inline-flex items-center gap-2.5 rounded">
      <span className="inline-flex items-center justify-center w-8 h-8 rounded bg-primary text-on-primary">
        <Briefcase className="w-4 h-4" aria-hidden="true" />
      </span>
      <span className="text-title-md text-on-surface">RecruitAI</span>
    </Link>
  );
}

/** Réserve un groupe de routes à un rôle (ou à tout utilisateur connecté). */
export function RouteProtegee({ role }) {
  const { utilisateur } = useStore();
  const location = useLocation();
  const contexte = useOutletContext();
  if (!utilisateur) return <Navigate to="/connexion" replace state={{ retour: location.pathname + location.search }} />;
  if (role && utilisateur.role !== role) return <Navigate to={ACCUEIL_ROLE[utilisateur.role]} replace />;
  return <Outlet context={contexte} />;
}

function MenuUtilisateur() {
  const { utilisateur, deconnexion } = useStore();
  const [ouvert, setOuvert] = useState(false);
  const ref = useRef(null);

  useFermetureMenu(ref, ouvert, setOuvert);

  const item = 'w-full flex items-center gap-2 px-3 py-2 text-body-md';
  const normal = `${item} text-on-surface hover:bg-surface-muted`;
  return (
    <div className="relative" ref={ref}>
      <button
        type="button"
        aria-label="Menu du compte"
        aria-expanded={ouvert}
        onClick={() => setOuvert(!ouvert)}
        className="inline-flex items-center gap-2.5 px-2.5 py-1.5 rounded border border-outline bg-surface hover:bg-surface-muted"
      >
        <span className="inline-flex items-center justify-center w-7 h-7 rounded-full bg-primary-soft text-on-primary-soft text-label-sm">{initiales(utilisateur)}</span>
        <span className="hidden sm:inline text-label-md text-on-surface">{nomComplet(utilisateur)}</span>
        <ChevronDown className="w-4 h-4 text-text-muted" aria-hidden="true" />
      </button>
      {ouvert && (
        <div onClick={() => setOuvert(false)} className="absolute right-0 mt-2 w-48 bg-surface border border-outline rounded shadow-md py-1 z-30 animate-entree">
          {utilisateur.role === 'candidat' && (
            <Link to="/candidat/profil" className={normal}><User className="w-4 h-4 text-text-muted" aria-hidden="true" />Mon profil</Link>
          )}
          <Link to="/parametres" className={normal}><Settings className="w-4 h-4 text-text-muted" aria-hidden="true" />Paramètres</Link>
          <div className="my-1 border-t border-outline" />
          <Link to="/connexion" onClick={deconnexion} className={`${item} text-error hover:bg-error-soft`}><LogOut className="w-4 h-4" aria-hidden="true" />Déconnexion</Link>
        </div>
      )}
    </div>
  );
}

/** Coquille des espaces connectés : barre latérale + en-tête. */
export function LayoutEspace() {
  const { utilisateur, notifications } = useStore();
  useAnalyseCv();
  const [menu, setMenu] = useState(false);
  const [titre, setTitre] = useState('');
  const { badge, liens } = NAVIGATION[utilisateur.role];
  const nonLues = notifications.filter((n) => n.userId === utilisateur.id && !n.lue).length;

  return (
    <div className="min-h-screen flex">
      {menu && <div className="fixed inset-0 z-30 bg-on-surface/40 lg:hidden" onClick={() => setMenu(false)} aria-hidden="true" />}
      <aside className={`${menu ? 'flex fixed inset-y-0 left-0 z-40' : 'hidden'} lg:flex lg:sticky lg:top-0 lg:z-auto h-screen w-64 shrink-0 flex-col bg-surface border-r border-outline`}>
        <div className="h-16 px-6 border-b border-outline flex items-center justify-between shrink-0">
          <Logo />
          <span className={`text-label-sm px-2 py-0.5 rounded ${utilisateur.role === 'admin' ? 'bg-surface-muted text-on-surface-muted' : 'bg-primary-soft text-on-primary-soft'}`}>{badge}</span>
          {menu && (
            <button type="button" aria-label="Fermer le menu" className="lg:hidden p-1 rounded text-text-secondary hover:bg-surface-muted" onClick={() => setMenu(false)}>
              <X className="w-4 h-4" aria-hidden="true" />
            </button>
          )}
        </div>
        <nav aria-label="Navigation de l'espace" className="flex-1 p-4 flex flex-col gap-1 overflow-y-auto">
          {liens.map(({ to, label, icone: Icone, end }) => (
            <NavLink
              key={to}
              to={to}
              end={end}
              onClick={() => setMenu(false)}
              className={({ isActive }) =>
                `flex items-center gap-3 px-3 py-2.5 rounded text-label-lg ${isActive ? 'bg-primary-soft text-on-primary-soft' : 'text-text-secondary hover:bg-surface-muted hover:text-on-surface'}`
              }
            >
              <Icone className="w-4 h-4 shrink-0" aria-hidden="true" />
              {label}
            </NavLink>
          ))}
        </nav>
      </aside>

      <div className="flex-1 flex flex-col min-w-0">
        <header className="h-16 bg-surface border-b border-outline px-4 sm:px-6 flex items-center justify-between gap-4 sticky top-0 z-20">
          <div className="flex items-center gap-3 min-w-0">
            <button type="button" aria-label="Ouvrir le menu" onClick={() => setMenu(true)} className="lg:hidden inline-flex items-center justify-center w-9 h-9 shrink-0 rounded border border-outline bg-surface text-text-secondary hover:bg-surface-muted">
              <Menu className="w-4 h-4" aria-hidden="true" />
            </button>
            <h1 className="text-title-lg text-on-surface truncate">{titre}</h1>
          </div>
          <div className="flex items-center gap-3 shrink-0">
            <NavLink
              to="/notifications"
              aria-label={nonLues ? `Notifications, ${nonLues} non lues` : 'Notifications'}
              className={({ isActive }) =>
                `relative inline-flex items-center justify-center w-9 h-9 rounded border ${isActive ? 'border-primary bg-primary-soft text-primary' : 'border-outline bg-surface text-text-secondary hover:bg-surface-muted hover:text-on-surface'}`
              }
            >
              <Bell className="w-4 h-4" aria-hidden="true" />
              {nonLues > 0 && <span className="absolute top-1.5 right-1.5 w-2 h-2 rounded-full bg-primary" aria-hidden="true" />}
            </NavLink>
            <MenuUtilisateur />
          </div>
        </header>
        <Outlet context={setTitre} />
      </div>
    </div>
  );
}

const LARGEURS = { '4xl': 'max-w-4xl', '5xl': 'max-w-5xl', '6xl': 'max-w-6xl', '7xl': 'max-w-7xl' };

/** Contenu d'une page d'un espace connecté ; transmet son titre à l'en-tête. */
export function Page({ titre, largeur = '7xl', children }) {
  const setTitre = useOutletContext();
  useEffect(() => {
    setTitre?.(titre);
    document.title = `${titre} — RecruitAI`;
  }, [titre, setTitre]);
  return (
    <main className={`flex-1 p-4 sm:p-6 lg:p-8 flex flex-col gap-6 w-full mx-auto ${LARGEURS[largeur]}`}>{children}</main>
  );
}

/** Pages de connexion, d'inscription et de mot de passe oublié. */
export function LayoutAuth({ titre, intro, large = false, lien = { to: '/', label: "Retour à l'accueil" }, apres, children }) {
  const largeur = `${large ? 'max-w-lg' : 'max-w-md'} w-full mx-auto`;
  useEffect(() => { document.title = `${titre} — RecruitAI`; }, [titre]);
  return (
    <div className="min-h-screen flex flex-col justify-between px-4 py-8">
      <header className={`${largeur} flex items-center justify-between`}>
        <Logo />
        <Link to={lien.to} className="text-label-md text-text-secondary hover:text-on-surface">{lien.label}</Link>
      </header>
      <main className={`${largeur} my-8`}>
        <div className="bg-surface border border-outline rounded p-6 sm:p-8 shadow-sm">
          <h1 className="text-headline-lg text-on-surface mb-1">{titre}</h1>
          <p className="text-body-md text-text-secondary mb-6">{intro}</p>
          {children}
        </div>
        {apres}
      </main>
      <footer className={`${largeur} text-center text-body-sm text-text-muted`}>© 2026 RecruitAI</footer>
    </div>
  );
}
