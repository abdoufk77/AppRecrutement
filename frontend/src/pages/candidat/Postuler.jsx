import { useState } from 'react';
import { useParams } from 'react-router-dom';
import { CircleAlert, CircleCheck, FileText, LockKeyhole } from 'lucide-react';
import Introuvable from '../../components/Introuvable';
import { DepotCv } from '../../components/Cv';
import { Page } from '../../components/Layouts';
import { Alerte, Badge, Bouton, Carte, Champ, FilAriane, lireFormulaire, ZoneTexte } from '../../components/ui';
import { useCandidat } from '../../context/StoreContext';
import { formatDate, formatTaille } from '../../lib/format';

export default function Postuler() {
  const { id } = useParams();
  const { utilisateur, profil, offreDe, estOuverte, mesCandidatures, postuler, importerCv } = useCandidat();
  const [choix, setChoix] = useState(profil.cv ? 'actuel' : 'nouveau');
  const [fichier, setFichier] = useState(null);
  const [envoyee, setEnvoyee] = useState(false);
  const [enCours, setEnCours] = useState(false);
  const offre = offreDe(id);
  if (!offre) return <Introuvable titre="Postuler à l'offre" retour="/candidat/offres" label="Retour aux offres" />;

  const existante = mesCandidatures.find((c) => c.offreId === id);
  const ouverte = estOuverte(offre);
  const cvPret = choix === 'actuel' ? Boolean(profil.cv) : Boolean(fichier);

  const soumettre = async (e) => {
    e.preventDefault();
    const { message } = lireFormulaire(e.currentTarget);
    setEnCours(true);
    // Un nouveau CV est d'abord enregistré (stockage-service), puis la candidature est déposée.
    const cvPrepare = choix === 'nouveau' ? await importerCv(utilisateur.id, fichier) : true;
    const ok = cvPrepare && (await postuler(utilisateur.id, id, { message }));
    setEnCours(false);
    if (ok) {
      setEnvoyee(true);
      window.scrollTo({ top: 0 });
    }
  };

  const option = (actif) => `p-4 rounded border ${actif ? 'border-primary bg-primary-soft' : 'border-outline hover:border-outline-strong'}`;
  const radio = (valeur) => (
    <input type="radio" name="choixCv" checked={choix === valeur} onChange={() => setChoix(valeur)} className="w-4 h-4 text-primary focus:ring-primary" />
  );

  return (
    <Page titre="Postuler à l'offre" largeur="4xl">
      <FilAriane items={[{ label: 'Offres', to: '/candidat/offres' }, { label: "Détail de l'offre", to: `/candidat/offres/${id}` }, { label: 'Postuler' }]} />
      <Carte className="p-5 flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <Badge className="mb-2">{offre.contrat}</Badge>
          <h2 className="text-title-lg text-on-surface">{offre.titre}</h2>
          <p className="text-body-sm text-text-secondary">{offre.entreprise} • {offre.ville} • {offre.duree}</p>
        </div>
        <span className="text-body-sm text-text-muted tabular-nums shrink-0">Date limite : {formatDate(offre.limite)}</span>
      </Carte>

      {envoyee ? (
        <Alerte ton="succes" icone={CircleCheck} titre="Candidature envoyée avec succès" role="status">
          Votre demande est enregistrée : la validation de l'offre et l'analyse de votre CV se poursuivent en arrière-plan. Suivez l'avancement dans « Mes candidatures ».
        </Alerte>
      ) : existante ? (
        <Alerte ton="erreur" icone={CircleAlert} titre="Candidature déjà existante" role="alert">
          Vous avez déjà une candidature active pour cette offre. Consultez son statut depuis votre espace « Mes candidatures ».
        </Alerte>
      ) : (
        !ouverte && (
          <Alerte ton="alerte" icone={LockKeyhole} titre="Offre clôturée" role="alert">
            Cette offre n'accepte plus de candidatures.
          </Alerte>
        )
      )}

      {existante || !ouverte ? (
        <div className="flex flex-wrap gap-3">
          {existante && <Bouton to={`/candidat/candidatures/${existante.id}`} taille="lg">Suivre ma candidature</Bouton>}
          <Bouton to="/candidat/offres" variante="secondaire" taille="lg">Parcourir les offres</Bouton>
        </div>
      ) : (
        <form onSubmit={soumettre}>
          <Carte as="div" className="p-6 flex flex-col gap-6">
            <fieldset className="flex flex-col gap-3">
              <legend className="text-title-md text-on-surface mb-3">Sélectionnez votre CV (PDF)</legend>
              {profil.cv && (
                <label className={`${option(choix === 'actuel')} flex flex-wrap items-center justify-between gap-3 cursor-pointer`}>
                  <span className="flex items-center gap-3 min-w-0">
                    {radio('actuel')}
                    <span className="min-w-0">
                      <span className="text-label-md text-on-surface block break-all">{profil.cv.nom}</span>
                      <span className="text-body-sm text-text-secondary">Importé le {formatDate(profil.cv.date)} • {formatTaille(profil.cv.taille)}</span>
                    </span>
                  </span>
                  <span className="text-label-sm px-2.5 py-0.5 rounded-full bg-surface text-primary border border-outline">CV actuel</span>
                </label>
              )}
              <div className={`${option(choix === 'nouveau')} flex flex-col gap-3`}>
                <label className="flex items-center gap-3 cursor-pointer">
                  {radio('nouveau')}
                  <span className="text-label-md text-on-surface">Importer un nouveau fichier PDF</span>
                </label>
                <DepotCv compact onFichier={(f) => { setFichier(f); setChoix('nouveau'); }} />
                {fichier && (
                  <p className="inline-flex items-center gap-2 text-label-md text-on-surface break-all">
                    <FileText className="w-4 h-4 text-primary shrink-0" aria-hidden="true" />{fichier.name} ({formatTaille(fichier.size)})
                  </p>
                )}
              </div>
            </fieldset>
            <Champ label="Message de motivation (optionnel)">
              <ZoneTexte name="message" placeholder="Présentez brièvement votre parcours, votre disponibilité pour le stage PFE et votre intérêt pour l'équipe..." />
            </Champ>
            <div className="pt-4 border-t border-outline flex flex-wrap items-center justify-end gap-3">
              <Bouton to={`/candidat/offres/${id}`} variante="secondaire" taille="lg">Annuler</Bouton>
              <Bouton type="submit" taille="lg" disabled={!cvPret || enCours}>{enCours ? 'Envoi en cours…' : 'Confirmer la candidature'}</Bouton>
            </div>
          </Carte>
        </form>
      )}
    </Page>
  );
}
