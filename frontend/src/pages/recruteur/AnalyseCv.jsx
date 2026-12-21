import { useEffect, useState } from 'react';
import { useParams } from 'react-router-dom';
import { CircleAlert, CircleCheck, Info, LoaderCircle, RotateCw, TriangleAlert } from 'lucide-react';
import Introuvable from '../../components/Introuvable';
import { Page } from '../../components/Layouts';
import { Alerte, Badge, Bouton, Carte, Etiquettes, FilAriane, Progression } from '../../components/ui';
import { useRecruteur } from '../../context/StoreContext';
import { adequation } from '../../lib/analyse';
import { nomComplet } from '../../lib/format';

const resumer = ({ correspondantes: ok, manquantes }, profil) => {
  const total = ok.length + manquantes.length;
  const suite = profil.experiences.length
    ? ` Le profil mentionne aussi une expérience : ${profil.experiences[0].titre}, ${profil.experiences[0].lieu}.`
    : " Aucune expérience professionnelle n'est mentionnée.";
  return `Le CV couvre ${ok.length} des ${total} compétences demandées${ok.length ? ` (${ok.join(', ')})` : ''}.${suite}`;
};

export default function AnalyseCv() {
  const { id } = useParams();
  const { mesCandidatures, offreDe, utilisateurDe, profilDe, relancerAnalyse } = useRecruteur();
  const [chargement, setChargement] = useState(false);
  const c = mesCandidatures.find((x) => x.id === id);

  useEffect(() => {
    if (!chargement) return undefined;
    const t = setTimeout(() => {
      relancerAnalyse(id);
      setChargement(false);
    }, 1500);
    return () => clearTimeout(t);
  }, [chargement, id, relancerAnalyse]);

  if (!c) return <Introuvable titre="Analyse IA du CV" retour="/recruteur/candidatures" label="Retour aux candidatures" />;
  const a = c.analyse;
  const nom = nomComplet(utilisateurDe(c.candidatId));
  const profil = profilDe(c.candidatId);
  const ton = a && (a.score >= 75 ? 'succes' : a.score >= 50 ? 'alerte' : 'erreur');
  const extraits = [
    ['Formation', profil.formations.map((f) => `${f.titre}, ${f.lieu} (${f.periode})`)],
    ['Expérience', profil.experiences.map((e) => `${e.titre}, ${e.lieu} (${e.periode})`)],
    ['Projets', profil.projets.map((p) => p.titre)],
  ];

  return (
    <Page titre="Analyse IA du CV" largeur="6xl">
      <FilAriane items={[{ label: 'Candidatures', to: '/recruteur/candidatures' }, { label: nom, to: `/recruteur/candidatures/${id}` }, { label: 'Analyse IA' }]} />
      <Alerte icone={Info} titre="L'analyse IA est une aide à la décision. La décision finale appartient au recruteur." />

      <Carte className="p-5 flex flex-col md:flex-row md:items-center justify-between gap-4">
        <div>
          <h2 className="text-title-lg text-on-surface">{nom}</h2>
          <p className="text-body-md text-text-secondary">Offre évaluée : {offreDe(c.offreId)?.titre ?? '—'}</p>
        </div>
        <Bouton variante="secondaire" icone={RotateCw} disabled={chargement} onClick={() => setChargement(true)}>Relancer l'analyse</Bouton>
      </Carte>

      {chargement ? (
        <Carte role="status" className="p-6 flex flex-col gap-4">
          <div className="flex items-center gap-3">
            <LoaderCircle className="w-5 h-5 text-primary animate-spin" aria-hidden="true" />
            <h3 className="text-title-md text-on-surface">Analyse IA du CV en cours...</h3>
          </div>
          <div className="h-4 w-2/3 rounded bg-surface-muted" />
          <div className="h-4 w-1/2 rounded bg-surface-muted" />
        </Carte>
      ) : !a ? (
        <Carte role="alert" className="!border-error p-6 flex flex-col sm:flex-row sm:items-center justify-between gap-4">
          <div className="flex items-start gap-3">
            <TriangleAlert className="w-5 h-5 text-error shrink-0 mt-0.5" aria-hidden="true" />
            <div>
              <h3 className="text-title-md text-on-surface">Analyse IA indisponible</h3>
              <p className="text-body-sm text-text-secondary">Le résultat de l'analyse n'est pas encore disponible (ou le service n'a pas pu traiter ce CV). Vous pouvez consulter le PDF manuellement ou actualiser.</p>
            </div>
          </div>
          <Bouton to={`/recruteur/candidatures/${id}`} variante="secondaire">Consulter le CV</Bouton>
        </Carte>
      ) : (
        <>
          <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
            <Carte className="lg:col-span-4 p-6 flex flex-col justify-between gap-4">
              <div>
                <h3 className="text-title-md text-on-surface">Score de correspondance</h3>
                <p className="text-body-sm text-text-secondary">Calculé par ia-service à partir du CV</p>
              </div>
              <div className="flex flex-wrap items-center gap-2">
                <span className="text-display-lg text-primary tabular-nums">{a.score} %</span>
                <Badge ton={ton}>{adequation(a.score)}</Badge>
              </div>
              <Progression valeur={a.score} label="Score de correspondance" />
            </Carte>
            <Carte className="lg:col-span-8 p-6 flex flex-col gap-4">
              <h3 className="text-title-md text-on-surface">Résumé généré par l'IA & explication du score</h3>
              <p className="text-body-md text-text-secondary">{a.resume ?? resumer(a, profil)}</p>
              {a.technique != null && (
                <dl className="mt-auto pt-3 border-t border-outline grid grid-cols-1 sm:grid-cols-3 gap-4 text-body-sm">
                  {[['Compétences techniques', a.technique, 60], ['Formation & niveau', a.formation, 20], ['Expérience & projets', a.experience, 20]].map(([k, v, max]) => (
                    <div key={k}><dt className="text-text-muted">{k}</dt><dd className="text-on-surface tabular-nums">{v} / {max} pts</dd></div>
                  ))}
                </dl>
              )}
            </Carte>
          </div>
          <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
            <Carte className="p-6 flex flex-col gap-4">
              <h3 className="flex items-center gap-2 text-title-md text-on-surface"><CircleCheck className="w-5 h-5 text-success shrink-0" aria-hidden="true" />Compétences correspondantes</h3>
              {a.correspondantes.length ? <Etiquettes ton="succes" items={a.correspondantes} /> : <p className="text-body-sm text-text-muted">Aucune</p>}
            </Carte>
            <Carte className="p-6 flex flex-col gap-4">
              <h3 className="flex items-center gap-2 text-title-md text-on-surface"><CircleAlert className="w-5 h-5 text-warning shrink-0" aria-hidden="true" />Compétences manquantes ou non mentionnées</h3>
              {a.manquantes.length ? <Etiquettes ton="alerte" items={a.manquantes} /> : <p className="text-body-sm text-text-muted">Aucune</p>}
            </Carte>
          </div>
          <Carte className="p-6 flex flex-col gap-4">
            <h3 className="text-title-md text-on-surface">Informations extraites du CV</h3>
            <div className="grid grid-cols-1 md:grid-cols-3 gap-4 text-body-sm">
              {extraits.map(([titre, lignes]) => (
                <div key={titre} className="p-4 rounded border border-outline bg-background">
                  <p className="text-label-md text-on-surface mb-1">{titre}</p>
                  {lignes.length ? lignes.map((l) => <p key={l} className="text-text-secondary">{l}</p>) : <p className="text-text-muted">Non mentionné</p>}
                </div>
              ))}
            </div>
          </Carte>
        </>
      )}
    </Page>
  );
}
