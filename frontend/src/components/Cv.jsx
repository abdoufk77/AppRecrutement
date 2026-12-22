import { useEffect, useMemo, useState } from 'react';
import { CloudUpload } from 'lucide-react';
import { fichiersCv, verifierPdf } from '../lib/cv';
import { fichiers } from '../api/services';
import { nomComplet } from '../lib/format';
import { Bouton, IconeFond, Modale } from './ui';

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

/**
 * Aperçu d'un CV. Le vrai PDF est lu depuis stockage-service (cvId) et affiché dans la page, sans téléchargement ;
 * à défaut (fichier importé à l'instant, PDF introuvable), on affiche une mise en page du profil.
 * sansBarre masque les boutons du lecteur PDF (télécharger, imprimer) : pratique pour consulter, mais ce n'est
 * pas une protection, le recruteur garde le bouton « Télécharger » de la page.
 */
export function ApercuCv({ candidat, profil, cvId, sansBarre = false, hauteur = 'h-[70vh]' }) {
  const local = fichiersCv.get(candidat.id);
  const urlLocale = useMemo(() => local && URL.createObjectURL(local), [local]);
  useEffect(() => () => urlLocale && URL.revokeObjectURL(urlLocale), [urlLocale]);
  const [distant, setDistant] = useState({ id: null, url: null, etat: 'rien' });
  useEffect(() => {
    if (local || !cvId) return undefined;
    let annule = false;
    let adresse = null;
    setDistant({ id: cvId, url: null, etat: 'charge' });
    fichiers.apercu(cvId).then((url) => {
      adresse = url;
      if (annule) { if (url) URL.revokeObjectURL(url); return; }
      setDistant({ id: cvId, url, etat: url ? 'pret' : 'echec' });
    });
    return () => { annule = true; if (adresse) URL.revokeObjectURL(adresse); };
  }, [local, cvId]);

  const options = `#${sansBarre ? 'toolbar=0&' : ''}navpanes=0&view=FitH`;
  const url = urlLocale ?? (distant.id === cvId ? distant.url : null);
  if (url) return <iframe title={`CV de ${nomComplet(candidat)}`} src={url + options} className={`w-full ${hauteur} min-h-[420px] border border-outline rounded bg-white`} />;
  if (!local && cvId && distant.etat === 'charge') {
    return <p role="status" className={`${hauteur} min-h-[420px] flex items-center justify-center text-body-sm text-text-muted`}>Chargement du CV…</p>;
  }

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

/** Fenêtre de lecture du CV en grand, sans quitter la page. */
export function VisionneuseCv({ candidat, profil, cvId, nom, sansBarre = false, onFermer }) {
  return (
    <Modale plein titre={nom ?? `CV de ${nomComplet(candidat)}`} onFermer={onFermer}>
      <ApercuCv candidat={candidat} profil={profil} cvId={cvId} sansBarre={sansBarre} hauteur="h-[78vh]" />
      <div className="flex justify-end"><Bouton variante="secondaire" onClick={onFermer}>Fermer</Bouton></div>
    </Modale>
  );
}
