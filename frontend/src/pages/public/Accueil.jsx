import { useEffect } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { ArrowRight, CircleCheckBig, FileText, MapPin, Search, Sparkles } from 'lucide-react';
import LayoutPublic from '../../components/LayoutPublic';
import { CarteOffre } from '../../components/offres';
import { Bouton, IconeFond, lireFormulaire, Saisie, Selection } from '../../components/ui';
import { useStore } from '../../context/StoreContext';
import { VILLES } from '../../data/constantes';

const ETAPES = [
  { icone: FileText, titre: 'Complétez votre profil et déposez votre CV', texte: 'Importez votre CV au format PDF. Notre outil extrait automatiquement vos compétences techniques et académiques.' },
  { icone: Sparkles, titre: 'Découvrez les offres adaptées', texte: 'Comparez votre profil aux exigences des stages PFE et emplois au Maroc et identifiez les compétences à renforcer.' },
  { icone: CircleCheckBig, titre: 'Postulez et suivez chaque étape', texte: "Envoyez votre candidature en un clic et consultez l'évolution de votre dossier en temps réel avec les équipes de recrutement." },
];

export default function Accueil() {
  const { offres, estOuverte } = useStore();
  const navigate = useNavigate();
  useEffect(() => { document.title = 'RecruitAI — Trouvez votre prochain stage ou emploi'; }, []);

  const rechercher = (e) => {
    e.preventDefault();
    const { q, ville } = lireFormulaire(e.currentTarget);
    const params = new URLSearchParams(Object.entries({ q, ville }).filter(([, v]) => v));
    navigate(`/candidat/offres${params.size ? `?${params}` : ''}`);
  };

  return (
    <LayoutPublic>
        <section className="bg-surface border-b border-outline">
          <div className="max-w-5xl mx-auto px-4 sm:px-6 py-16 md:py-20 text-center flex flex-col items-center gap-6">
            <h1 className="text-display-lg-mobile md:text-display-lg text-on-surface max-w-2xl">Trouvez votre prochain stage ou emploi</h1>
            <p className="text-body-lg text-text-secondary max-w-2xl text-pretty">
              Connectez votre profil académique ou professionnel aux entreprises qui recrutent au Maroc, avec une analyse intelligente de votre CV.
            </p>
            <form role="search" onSubmit={rechercher} className="w-full max-w-4xl bg-surface border border-outline rounded p-2 shadow-sm grid grid-cols-1 md:grid-cols-12 gap-2 mt-2">
              <Saisie type="search" name="q" icone={Search} aria-label="Poste, mot-clé ou compétence" placeholder="Ex. Stage PFE Java, Data Analyst, React..." className="md:col-span-5" />
              <span className="md:col-span-3 relative flex items-center">
                <MapPin className="absolute left-3 w-4 h-4 text-text-muted pointer-events-none" aria-hidden="true" />
                <Selection name="ville" aria-label="Ville" vide="Toutes les villes" options={VILLES} className="!pl-9" />
              </span>
              <Bouton type="submit" taille="lg" className="md:col-span-4">Rechercher une offre</Bouton>
            </form>
          </div>
        </section>

        <section id="offres-recentes" className="max-w-7xl mx-auto px-4 sm:px-6 py-12 scroll-mt-16">
          <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 mb-6">
            <div>
              <h2 className="text-headline-lg text-on-surface">Offres récentes</h2>
              <p className="text-body-md text-text-secondary">Opportunités de stages PFE et premiers emplois publiées récemment</p>
            </div>
            <Link to="/candidat/offres" className="inline-flex items-center gap-1.5 text-label-lg text-primary hover:underline">
              Voir toutes les offres <ArrowRight className="w-4 h-4" aria-hidden="true" />
            </Link>
          </div>
          <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">
            {offres.filter(estOuverte).slice(0, 3).map((o) => <CarteOffre key={o.id} offre={o} />)}
          </div>
        </section>

        <section className="bg-surface border-t border-outline">
          <div className="max-w-7xl mx-auto px-4 sm:px-6 py-12">
            <h2 className="text-headline-lg text-on-surface">Comment fonctionne RecruitAI</h2>
            <p className="text-body-md text-text-secondary mb-8">Un parcours simple de la création de votre profil jusqu'au suivi de vos entretiens.</p>
            <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
              {ETAPES.map(({ icone, titre, texte }) => (
                <div key={titre} className="bg-background border border-outline rounded p-6 flex flex-col gap-3">
                  <IconeFond icone={icone} />
                  <h3 className="text-title-md text-on-surface">{titre}</h3>
                  <p className="text-body-md text-text-secondary">{texte}</p>
                </div>
              ))}
            </div>
          </div>
        </section>
    </LayoutPublic>
  );
}
