import { useEffect } from 'react';
import { Building2, Check, GraduationCap, Scale, ShieldCheck, Sparkles } from 'lucide-react';
import LayoutPublic from '../../components/LayoutPublic';
import { Bouton, Carte, IconeFond } from '../../components/ui';
import { useStore } from '../../context/StoreContext';

const PUBLICS = [
  {
    icone: GraduationCap,
    titre: 'Pour les candidats',
    points: ['Des stages PFE, stages, CDI et CDD réunis au même endroit', 'Une lecture de votre CV qui met en avant vos compétences', 'Un suivi clair de chaque candidature, de l’envoi à la réponse'],
  },
  {
    icone: Building2,
    titre: 'Pour les recruteurs',
    points: ['La publication et la gestion de vos offres', 'Des candidatures regroupées, filtrables par offre et par statut', 'Un score de correspondance détaillé pour chaque CV'],
  },
];

const PRINCIPES = [
  { icone: Scale, titre: 'La décision reste humaine', texte: "L'analyse IA est une aide à la décision. Le choix final appartient toujours au recruteur." },
  { icone: Sparkles, titre: 'Un score expliqué', texte: 'Compétences trouvées, compétences manquantes, détail des points : chaque score peut être compris.' },
  { icone: ShieldCheck, titre: 'Un accès limité par rôle', texte: "Un recruteur ne consulte que les candidatures des offres qui lui sont assignées." },
];

export default function APropos() {
  const { utilisateur } = useStore();
  useEffect(() => { document.title = 'À propos — RecruitAI'; }, []);
  return (
    <LayoutPublic>
      <section className="bg-surface border-b border-outline">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 py-12 md:py-16">
          <h1 className="text-display-lg-mobile md:text-display-lg text-on-surface max-w-3xl">Rapprocher les étudiants et les entreprises qui recrutent au Maroc</h1>
          <p className="mt-4 text-body-lg text-text-secondary max-w-2xl">
            RecruitAI est une plateforme de recrutement académique et professionnel. Elle aide les étudiants à trouver un stage de fin d'études ou un premier emploi, et les équipes de recrutement à étudier chaque candidature plus facilement.
          </p>
        </div>
      </section>

      <section className="max-w-7xl mx-auto px-4 sm:px-6 py-12">
        <h2 className="text-headline-lg text-on-surface mb-6">Ce que la plateforme vous apporte</h2>
        <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
          {PUBLICS.map(({ icone, titre, points }) => (
            <Carte as="article" key={titre} className="p-6 flex flex-col gap-4">
              <div className="flex items-center gap-3">
                <IconeFond icone={icone} />
                <h3 className="text-title-lg text-on-surface">{titre}</h3>
              </div>
              <ul className="flex flex-col gap-3">
                {points.map((p) => (
                  <li key={p} className="flex items-start gap-2.5 text-body-md text-text-secondary">
                    <Check className="w-4 h-4 mt-0.5 text-primary shrink-0" aria-hidden="true" />{p}
                  </li>
                ))}
              </ul>
            </Carte>
          ))}
        </div>
      </section>

      <section className="bg-surface border-y border-outline">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 py-12">
          <h2 className="text-headline-lg text-on-surface mb-6">Notre façon d'utiliser l'IA</h2>
          <div className="grid grid-cols-1 md:grid-cols-3 gap-8">
            {PRINCIPES.map(({ icone, titre, texte }) => (
              <div key={titre} className="flex flex-col gap-3">
                <IconeFond icone={icone} />
                <h3 className="text-title-md text-on-surface">{titre}</h3>
                <p className="text-body-md text-text-secondary">{texte}</p>
              </div>
            ))}
          </div>
        </div>
      </section>

      <section className="max-w-7xl mx-auto px-4 sm:px-6 py-12 flex flex-col sm:flex-row sm:items-center justify-between gap-6">
        <div>
          <h2 className="text-headline-md text-on-surface">Vous recrutez, ou vous avez une question ?</h2>
          <p className="text-body-md text-text-secondary">Écrivez-nous pour ouvrir un compte recruteur ou en savoir plus.</p>
        </div>
        <div className="flex flex-wrap gap-3">
          <Bouton to="/contact" taille="lg" variante={utilisateur ? 'primaire' : 'secondaire'}>Nous contacter</Bouton>
          {!utilisateur && <Bouton to="/inscription" taille="lg">Créer un compte candidat</Bouton>}
        </div>
      </section>
    </LayoutPublic>
  );
}
