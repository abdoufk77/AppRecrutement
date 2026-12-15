import { useRef, useState } from 'react';
import { Download, Eye, FileText, LoaderCircle, RefreshCw, RotateCw, Sparkles, TriangleAlert } from 'lucide-react';
import { ApercuCv, DepotCv } from '../../components/Cv';
import { Page } from '../../components/Layouts';
import { Badge, Bouton, Carte, Etiquettes, IconeFond, Modale } from '../../components/ui';
import { useCandidat } from '../../context/StoreContext';
import { fichiersCv, telechargerCv } from '../../lib/cv';
import { formatDate, formatTaille, isoJour } from '../../lib/format';

export default function MonCv() {
  const { utilisateur, profil, majProfil, notifier } = useCandidat();
  const [apercu, setApercu] = useState(false);
  const depot = useRef(null);
  const { cv } = profil;

  const importer = (fichier) => {
    fichiersCv.set(utilisateur.id, fichier);
    majProfil(utilisateur.id, { cv: { nom: fichier.name, taille: fichier.size, date: isoJour(), etat: 'analyse', competences: [] } });
    notifier('CV importé');
  };

  return (
    <Page titre="Mon CV" largeur="5xl">
      <Carte className="p-6 flex flex-col gap-4">
        <h2 className="text-title-lg text-on-surface">Importer un CV (PDF)</h2>
        <div ref={depot}><DepotCv onFichier={importer} /></div>
      </Carte>

      {cv && (
        <Carte className="p-6 flex flex-col lg:flex-row lg:items-center justify-between gap-4">
          <div className="flex items-start gap-4 min-w-0">
            <IconeFond icone={FileText} taille="lg" />
            <div className="min-w-0">
              <h3 className="text-title-md text-on-surface break-all">{cv.nom}</h3>
              <p className="text-body-sm text-text-secondary tabular-nums">Importé le {formatDate(cv.date)} • {formatTaille(cv.taille)} • Stockage sécurisé MinIO</p>
            </div>
          </div>
          <div className="flex flex-wrap items-center gap-2">
            <Bouton variante="secondaire" icone={Eye} onClick={() => setApercu(true)}>Aperçu</Bouton>
            <Bouton variante="secondaire" icone={Download} onClick={() => telechargerCv(utilisateur, profil)}>Télécharger</Bouton>
            <Bouton icone={RefreshCw} onClick={() => depot.current.querySelector('input').click()}>Remplacer</Bouton>
          </div>
        </Carte>
      )}

      {cv?.etat === 'ok' && (
        <Carte className="p-6 flex flex-col gap-4">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <div className="flex items-center gap-2">
              <Sparkles className="w-5 h-5 text-primary" aria-hidden="true" />
              <h3 className="text-title-md text-on-surface">Compétences extraites par l'IA</h3>
            </div>
            <Badge ton="succes">Analyse réussie</Badge>
          </div>
          <p className="text-body-sm text-text-secondary">Ces compétences ont été détectées automatiquement dans votre CV pour améliorer les recommandations d'offres.</p>
          <Etiquettes ton="primaire" items={cv.competences} />
        </Carte>
      )}
      {cv?.etat === 'analyse' && (
        <Carte className="p-6 flex flex-col gap-4" role="status">
          <div className="flex items-center gap-3">
            <LoaderCircle className="w-5 h-5 text-primary animate-spin" aria-hidden="true" />
            <h3 className="text-title-md text-on-surface">Analyse du CV en cours...</h3>
          </div>
          <div className="h-4 w-3/4 rounded bg-surface-muted" />
          <div className="h-4 w-1/2 rounded bg-surface-muted" />
        </Carte>
      )}
      {cv?.etat === 'erreur' && (
        <Carte className="!border-error p-6 flex flex-col sm:flex-row sm:items-center justify-between gap-4" role="alert">
          <div className="flex items-start gap-3">
            <TriangleAlert className="w-5 h-5 text-error shrink-0 mt-0.5" aria-hidden="true" />
            <div>
              <h3 className="text-title-md text-on-surface">Impossible d'analyser le CV</h3>
              <p className="text-body-sm text-text-secondary">Le PDF est protégé par mot de passe. Importez une version sans protection, ou réessayez.</p>
            </div>
          </div>
          <Bouton icone={RotateCw} onClick={() => majProfil(utilisateur.id, { cv: { ...cv, etat: 'analyse' } })}>Réessayer</Bouton>
        </Carte>
      )}

      {apercu && (
        <Modale large titre={cv.nom} onFermer={() => setApercu(false)}>
          <ApercuCv candidat={utilisateur} profil={profil} />
          <div className="flex justify-end"><Bouton variante="secondaire" onClick={() => setApercu(false)}>Fermer</Bouton></div>
        </Modale>
      )}
    </Page>
  );
}
