import { useEffect, useMemo, useState } from 'react';
import { CloudUpload } from 'lucide-react';
import { fichiersCv, verifierPdf } from '../lib/cv';
import { nomComplet } from '../lib/format';
import { IconeFond } from './ui';

/** Zone d'import PDF : clic ou glisser-déposer, avec contrôle du format et de la taille. */
export function DepotCv({ onFichier, compact = false }) {
  const [survol, setSurvol] = useState(false);
  const [erreur, setErreur] = useState(null);

  const recevoir = async (fichier) => {
    if (!fichier) return;
    const probleme = await verifierPdf(fichier);
    setErreur(probleme);
    if (!probleme) onFichier(fichier);
  };

  return (
    <div className="flex flex-col gap-2">
      <label
        onDragOver={(e) => { e.preventDefault(); setSurvol(true); }}
        onDragLeave={() => setSurvol(false)}
        onDrop={(e) => { e.preventDefault(); setSurvol(false); recevoir(e.dataTransfer.files[0]); }}
        className={`border-dashed rounded text-center cursor-pointer flex flex-col items-center focus-within:border-primary ${survol ? 'border-primary bg-primary-soft' : 'border-outline-strong bg-background hover:border-primary'} ${compact ? 'border p-4 gap-1' : 'border-2 p-8 gap-2'}`}
      >
        {compact ? (
          <>
            <CloudUpload className="w-6 h-6 text-text-muted" aria-hidden="true" />
            <span className="text-body-sm text-text-secondary">Glissez-déposez votre CV au format PDF (max. 5 Mo)</span>
          </>
        ) : (
          <>
            <IconeFond icone={CloudUpload} rond taille="lg" />
            <span className="text-title-md text-on-surface">Glissez-déposez votre fichier PDF ici</span>
            <span className="text-body-sm text-text-secondary">ou cliquez pour parcourir votre appareil (format PDF uniquement, max. 5 Mo)</span>
          </>
        )}
        <input type="file" accept=".pdf,application/pdf" className="sr-only" onChange={(e) => { recevoir(e.target.files[0]); e.target.value = ''; }} />
      </label>
      {erreur && <p role="alert" className="text-body-sm text-error">{erreur}</p>}
    </div>
  );
}

/** Aperçu d'un CV : le PDF importé s'il est disponible, sinon une mise en page du profil. */
export function ApercuCv({ candidat, profil }) {
  const fichier = fichiersCv.get(candidat.id);
  const url = useMemo(() => fichier && URL.createObjectURL(fichier), [fichier]);
  useEffect(() => () => url && URL.revokeObjectURL(url), [url]);
  if (url) return <iframe title={`CV de ${nomComplet(candidat)}`} src={url} className="w-full h-[520px] border border-outline rounded" />;

  const rubriques = [
    ['Formation', profil.formations.map((f) => `${f.periode} : ${f.titre}, ${f.lieu}`)],
    ['Expérience', profil.experiences.map((e) => `${e.periode} : ${e.titre}, ${e.lieu}`)],
    ['Projets', profil.projets.map((p) => p.titre)],
    ['Compétences', profil.competences.length ? [profil.competences.join(', ')] : []],
  ].filter(([, lignes]) => lignes.length);
  return (
    <div className="bg-surface border border-outline rounded p-6 shadow-sm flex flex-col gap-4">
      <div className="border-b border-outline pb-3">
        <p className="text-title-lg text-on-surface">{nomComplet(candidat)}</p>
        <p className="text-body-sm text-text-secondary">{profil.titre || candidat.email}</p>
      </div>
      {rubriques.map(([titre, lignes]) => (
        <div key={titre}>
          <p className="text-label-md text-primary uppercase tracking-wide mb-1">{titre}</p>
          {lignes.map((l) => <p key={l} className="text-body-sm text-on-surface">{l}</p>)}
        </div>
      ))}
    </div>
  );
}
