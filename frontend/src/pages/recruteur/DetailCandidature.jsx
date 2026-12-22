import { useState } from 'react';
import { useParams } from 'react-router-dom';
import { Download, Eye, FileText, Sparkles } from 'lucide-react';
import Introuvable from '../../components/Introuvable';
import { ApercuCv, VisionneuseCv } from '../../components/Cv';
import { Page } from '../../components/Layouts';
import { Bouton, Carte, Confirmation, Etiquettes, FilAriane, Selection } from '../../components/ui';
import { useRecruteur } from '../../context/StoreContext';
import { STATUTS } from '../../data/constantes';
import { telechargerCv } from '../../lib/cv';
import { formatDate, initiales, nomComplet } from '../../lib/format';

const Bloc = ({ titre, elements }) =>
  elements.length > 0 && (
    <Carte className="p-6 flex flex-col gap-4">
      <h3 className="text-title-md text-on-surface">{titre}</h3>
      {elements.map((e) => (
        <div key={e.titre} className="p-3.5 rounded border border-outline bg-background">
          <div className="flex flex-wrap justify-between gap-x-2">
            <span className="text-label-lg text-on-surface">{e.titre}</span>
            {e.periode && <span className="text-body-sm text-text-muted tabular-nums">{e.periode}</span>}
          </div>
          {e.lieu && <p className="text-body-sm text-text-secondary">{e.lieu}</p>}
          {e.description && <p className="text-body-sm text-text-muted mt-1">{e.description}</p>}
        </div>
      ))}
    </Carte>
  );

export default function DetailCandidature() {
  const { id } = useParams();
  const { mesCandidatures, offreDe, utilisateurDe, profilDe, changerStatut, notifier } = useRecruteur();
  const [nouveau, setNouveau] = useState(null);
  const [cvOuvert, setCvOuvert] = useState(false);
  const c = mesCandidatures.find((x) => x.id === id);
  if (!c) return <Introuvable titre="Détail de la candidature" retour="/recruteur/candidatures" label="Retour aux candidatures" />;

  const candidat = utilisateurDe(c.candidatId);
  const profil = profilDe(c.candidatId);
  const offre = offreDe(c.offreId);
  const nom = nomComplet(candidat);
  const titres = { Acceptée: 'Accepter la candidature', Refusée: 'Refuser la candidature' };

  return (
    <Page titre="Détail de la candidature">
      <FilAriane items={[{ label: 'Candidatures', to: '/recruteur/candidatures' }, { label: `${nom} — ${offre.titre}` }]} />
      <Carte className="p-6 flex flex-col xl:flex-row xl:items-center justify-between gap-4">
        <div className="flex items-center gap-4 min-w-0">
          <span className="inline-flex items-center justify-center w-14 h-14 rounded-full bg-primary-soft text-on-primary-soft text-headline-md shrink-0">{initiales(candidat)}</span>
          <div className="min-w-0">
            <h2 className="text-headline-md text-on-surface">{nom}</h2>
            <p className="text-body-md text-text-secondary">Candidature à : {offre.titre}</p>
            <p className="text-body-sm text-text-muted tabular-nums break-words">{[candidat.email, profil.ville, `Soumise le ${formatDate(c.date)}`].filter(Boolean).join(' • ')}</p>
          </div>
        </div>
        <div className="flex flex-wrap items-center gap-3 xl:shrink-0">
          <Bouton to={`/recruteur/candidatures/${id}/analyse`} variante="ia" icone={Sparkles}>Analyse IA du CV {c.analyse ? `(${c.analyse.score} %)` : '(indisponible)'}</Bouton>
          <Selection aria-label="Modifier le statut" options={STATUTS} value={c.statut} onChange={setNouveau} className="!w-auto !py-2" />
          <Bouton variante="succes" disabled={c.statut === 'Acceptée'} onClick={() => setNouveau('Acceptée')}>Accepter</Bouton>
          <Bouton variante="danger" disabled={c.statut === 'Refusée'} onClick={() => setNouveau('Refusée')}>Refuser</Bouton>
        </div>
      </Carte>

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6 items-start">
        <div className="flex flex-col gap-6">
          {c.message && (
            <Carte className="p-6 flex flex-col gap-2">
              <h3 className="text-title-md text-on-surface">Message de motivation</h3>
              <p className="text-body-md text-text-secondary whitespace-pre-line break-words">{c.message}</p>
            </Carte>
          )}
          <Bloc titre="Formation" elements={profil.formations} />
          <Bloc titre="Expérience" elements={profil.experiences} />
          {profil.competences.length > 0 && (
            <Carte className="p-6 flex flex-col gap-3">
              <h3 className="text-title-md text-on-surface">Compétences</h3>
              <Etiquettes items={profil.competences} />
            </Carte>
          )}
          <Bloc titre="Projets académiques" elements={profil.projets} />
        </div>
        <Carte className="flex flex-col overflow-hidden">
          <div className="px-5 py-3.5 border-b border-outline flex items-center justify-between gap-2">
            <span className="flex items-center gap-2 text-label-md text-on-surface min-w-0">
              <FileText className="w-4 h-4 text-primary shrink-0" aria-hidden="true" /><span className="break-all">{c.cv}</span>
            </span>
            <span className="flex gap-2 shrink-0">
              <Bouton variante="secondaire" taille="sm" icone={Eye} onClick={() => setCvOuvert(true)}>Plein écran</Bouton>
              <Bouton variante="secondaire" taille="sm" icone={Download} onClick={() => telechargerCv(candidat, profil, c.cv, c.cvId)}>Télécharger</Bouton>
            </span>
          </div>
          <div className="p-4 bg-background"><ApercuCv candidat={candidat} profil={profil} cvId={c.cvId} sansBarre hauteur="h-[72vh]" /></div>
        </Carte>
      </div>

      {cvOuvert && <VisionneuseCv candidat={candidat} profil={profil} cvId={c.cvId} nom={c.cv} sansBarre onFermer={() => setCvOuvert(false)} />}

      {nouveau && (
        <Confirmation
          titre={titres[nouveau] ?? 'Confirmer le changement de statut'}
          danger={nouveau === 'Refusée'}
          onFermer={() => setNouveau(null)}
          onConfirmer={async () => { if (await changerStatut(id, nouveau)) notifier(`Statut mis à jour : ${nouveau}`); }}
        >
          Voulez-vous vraiment passer la candidature de {nom} au statut « {nouveau} » ? Une notification lui sera envoyée.
        </Confirmation>
      )}
    </Page>
  );
}
