import { useEffect } from 'react';
import { Route, Routes, useLocation } from 'react-router-dom';
import { CircleAlert, CircleCheck, LoaderCircle } from 'lucide-react';
import { useStore } from './context/StoreContext';
import { LayoutEspace, RouteProtegee } from './components/Layouts';
import Accueil from './pages/public/Accueil';
import APropos from './pages/public/APropos';
import Contact from './pages/public/Contact';
import Connexion from './pages/public/Connexion';
import Inscription from './pages/public/Inscription';
import MotDePasseOublie from './pages/public/MotDePasseOublie';
import PageSimple from './pages/public/PageSimple';
import TableauDeBordCandidat from './pages/candidat/TableauDeBord';
import { EspacePublic } from './components/LayoutPublic';
import Offres from './pages/candidat/Offres';
import DetailOffre from './pages/candidat/DetailOffre';
import Postuler from './pages/candidat/Postuler';
import MesCandidatures from './pages/candidat/MesCandidatures';
import DetailCandidature from './pages/candidat/DetailCandidature';
import MonProfil from './pages/candidat/MonProfil';
import MonCv from './pages/candidat/MonCv';
import AssistantCandidat from './pages/candidat/Assistant';
import Evenements from './pages/candidat/Evenements';
import TableauDeBordRecruteur from './pages/recruteur/TableauDeBord';
import MesOffres from './pages/recruteur/MesOffres';
import { CreerOffre, ModifierOffre } from './pages/recruteur/EditionOffre';
import Candidatures from './pages/recruteur/Candidatures';
import DetailCandidatureRecruteur from './pages/recruteur/DetailCandidature';
import AnalyseCv from './pages/recruteur/AnalyseCv';
import AssistantRecruteur from './pages/recruteur/Assistant';
import TableauDeBordAdmin from './pages/admin/TableauDeBord';
import Utilisateurs from './pages/admin/Utilisateurs';
import OffresAdmin from './pages/admin/Offres';
import Roles from './pages/admin/Roles';
import EvenementsAdmin from './pages/admin/Evenements';
import Notifications from './pages/commun/Notifications';
import Parametres from './pages/commun/Parametres';

function DefilementHaut() {
  const { pathname, hash } = useLocation();
  useEffect(() => {
    // Ancre simple uniquement : le retour de Keycloak place « #state=…&code=… » dans l'URL (sélecteur invalide)
    if (/^#[\w-]+$/.test(hash)) document.getElementById(hash.slice(1))?.scrollIntoView();
    else window.scrollTo({ top: 0, behavior: 'instant' });
  }, [pathname, hash]);
  return null;
}

function Toast() {
  const { toast } = useStore();
  return (
    <div aria-live="polite" className="fixed bottom-4 right-4 left-4 sm:left-auto z-50 pointer-events-none">
      {toast && (
        <p key={toast.id} className="flex items-center gap-2 px-4 py-3 rounded border border-outline bg-surface shadow-md text-label-md text-on-surface animate-entree">
          {toast.erreur
            ? <CircleAlert className="w-4 h-4 text-error shrink-0" aria-hidden="true" />
            : <CircleCheck className="w-4 h-4 text-success shrink-0" aria-hidden="true" />}
          {toast.texte}
        </p>
      )}
    </div>
  );
}

function Chargement() {
  const { erreurChargement, recharger, deconnexion } = useStore();
  return (
    <main className="min-h-screen flex flex-col items-center justify-center gap-4 p-6 text-center">
      {erreurChargement ? (
        <>
          <CircleAlert className="w-8 h-8 text-error" aria-hidden="true" />
          <h1 className="text-title-lg text-on-surface">Impossible de joindre le serveur</h1>
          <p className="text-body-md text-text-secondary max-w-md">{erreurChargement}</p>
          <div className="flex gap-3">
            <button type="button" onClick={recharger} className="px-4 py-2 rounded bg-primary text-on-primary text-label-md">Réessayer</button>
            <button type="button" onClick={deconnexion} className="px-4 py-2 rounded border border-outline-strong text-label-md">Se déconnecter</button>
          </div>
        </>
      ) : (
        <>
          <LoaderCircle className="w-8 h-8 text-primary animate-spin" aria-hidden="true" />
          <p className="text-body-md text-text-secondary" role="status">Chargement des données…</p>
        </>
      )}
    </main>
  );
}

export default function App() {
  const { pret } = useStore();
  if (!pret) return <Chargement />;
  return (
    <>
      <DefilementHaut />
      <Routes>
        <Route path="/" element={<Accueil />} />
        <Route path="/connexion/:espace?" element={<Connexion />} />
        <Route path="/inscription" element={<Inscription />} />
        <Route path="/mot-de-passe-oublie" element={<MotDePasseOublie />} />
        <Route path="/a-propos" element={<APropos />} />
        <Route path="/contact" element={<Contact />} />
        <Route path="/conditions" element={<PageSimple titre="Conditions d'utilisation" />} />
        <Route path="/confidentialite" element={<PageSimple titre="Politique de confidentialité" />} />

        {/* Consultation libre : offres et événements ne demandent pas de connexion (postuler, s'inscrire, oui) */}
        <Route element={<EspacePublic />}>
          <Route path="/offres" element={<Offres />} />
          <Route path="/offres/:id" element={<DetailOffre />} />
          <Route path="/evenements" element={<Evenements />} />
        </Route>

        <Route element={<RouteProtegee />}>
          <Route element={<LayoutEspace />}>
            <Route path="/notifications" element={<Notifications />} />
            <Route path="/parametres" element={<Parametres />} />

            <Route path="/candidat" element={<RouteProtegee role="candidat" />}>
              <Route index element={<TableauDeBordCandidat />} />
              <Route path="offres" element={<Offres />} />
              <Route path="offres/:id" element={<DetailOffre />} />
              <Route path="offres/:id/postuler" element={<Postuler />} />
              <Route path="candidatures" element={<MesCandidatures />} />
              <Route path="candidatures/:id" element={<DetailCandidature />} />
              <Route path="profil" element={<MonProfil />} />
              <Route path="cv" element={<MonCv />} />
              <Route path="assistant" element={<AssistantCandidat />} />
              <Route path="evenements" element={<Evenements />} />
            </Route>

            <Route path="/recruteur" element={<RouteProtegee role="recruteur" />}>
              <Route index element={<TableauDeBordRecruteur />} />
              <Route path="offres" element={<MesOffres />} />
              <Route path="offres/nouvelle" element={<CreerOffre />} />
              <Route path="offres/:id/modifier" element={<ModifierOffre />} />
              <Route path="candidatures" element={<Candidatures />} />
              <Route path="candidatures/:id" element={<DetailCandidatureRecruteur />} />
              <Route path="candidatures/:id/analyse" element={<AnalyseCv />} />
              <Route path="assistant" element={<AssistantRecruteur />} />
            </Route>

            <Route path="/admin" element={<RouteProtegee role="admin" />}>
              <Route index element={<TableauDeBordAdmin />} />
              <Route path="utilisateurs" element={<Utilisateurs />} />
              <Route path="offres" element={<OffresAdmin />} />
              <Route path="evenements" element={<EvenementsAdmin />} />
              <Route path="roles" element={<Roles />} />
            </Route>
          </Route>
        </Route>

        <Route path="*" element={<PageSimple titre="Page introuvable" texte="L'adresse demandée n'existe pas ou a été déplacée." />} />
      </Routes>
      <Toast />
    </>
  );
}
