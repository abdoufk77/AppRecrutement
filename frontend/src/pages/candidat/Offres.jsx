import { useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { Page } from '../../components/Layouts';
import { CarteOffre } from '../../components/offres';
import { Bouton, Carte, Pagination, Recherche, Selection, Vide } from '../../components/ui';
import { useCandidat } from '../../context/StoreContext';
import { CONTRATS, DOMAINES, VILLES } from '../../data/constantes';
import { correspond } from '../../lib/format';

const COMPETENCES = ['React', 'Spring Boot', 'Java 17', 'Python', 'Docker'];
const PAR_PAGE = 6;

/** Les filtres sont conservés dans l'adresse : une recherche peut être partagée ou retrouvée. */
export default function Offres() {
  const { offres, estOuverte, mesCandidatures } = useCandidat();
  const [params, setParams] = useSearchParams();
  const [page, setPage] = useState(1);

  const filtre = (cle) => params.get(cle) ?? '';
  const choisies = params.getAll('competence');
  const modifier = (maj) => {
    const suivants = new URLSearchParams(params);
    maj(suivants);
    setParams(suivants, { replace: true });
    setPage(1);
  };
  const definir = (cle) => (valeur) => modifier((p) => (valeur ? p.set(cle, valeur) : p.delete(cle)));
  const basculer = (c) =>
    modifier((p) => {
      p.delete('competence');
      (choisies.includes(c) ? choisies.filter((x) => x !== c) : [...choisies, c]).forEach((x) => p.append('competence', x));
    });

  // Une candidature annulée ne bloque pas : on peut postuler de nouveau.
  const deja = new Set(mesCandidatures.filter((c) => c.statut !== 'Annulée').map((c) => c.offreId));
  const afficherPostulees = filtre('postulees') === '1';
  const toutes = offres.filter(
    (o) =>
      estOuverte(o) &&
      (!filtre('ville') || o.ville === filtre('ville')) &&
      (!filtre('contrat') || o.contrat === filtre('contrat')) &&
      (!filtre('domaine') || o.domaine === filtre('domaine')) &&
      choisies.every((c) => o.competences.includes(c)) &&
      correspond(filtre('q'), o.titre, o.entreprise, o.ville, o.domaine, ...o.competences),
  );
  // Par défaut, les offres déjà postulées sont masquées (un interrupteur permet de les revoir, avec un badge).
  const resultats = afficherPostulees ? toutes : toutes.filter((o) => !deja.has(o.id));
  const masquees = toutes.length - resultats.length;
  const pages = Math.max(1, Math.ceil(resultats.length / PAR_PAGE));

  return (
    <Page titre="Offres">
      <Carte className="p-5 flex flex-col gap-4">
        <div className="grid grid-cols-1 md:grid-cols-12 gap-3">
          <Recherche valeur={filtre('q')} onChange={definir('q')} label="Rechercher par titre ou mot-clé" placeholder="Rechercher par intitulé, entreprise ou mot-clé..." className="md:col-span-12 xl:col-span-5" />
          <Selection aria-label="Ville" vide="Ville (Toutes)" options={VILLES} value={filtre('ville')} onChange={definir('ville')} className="md:col-span-4 xl:col-span-2" />
          <Selection aria-label="Type de contrat" vide="Contrat (Tous)" options={CONTRATS} value={filtre('contrat')} onChange={definir('contrat')} className="md:col-span-4 xl:col-span-2" />
          <Selection aria-label="Domaine" vide="Domaine (Tous)" options={DOMAINES} value={filtre('domaine')} onChange={definir('domaine')} className="md:col-span-4 xl:col-span-3" />
        </div>
        <div className="flex flex-wrap items-center justify-between gap-3 pt-3 border-t border-outline">
          <div className="flex flex-wrap items-center gap-2">
            <span className="text-label-sm text-text-secondary">Compétences :</span>
            {COMPETENCES.map((c) => (
              <button
                key={c}
                type="button"
                aria-pressed={choisies.includes(c)}
                onClick={() => basculer(c)}
                className={`px-2.5 py-1 rounded-full text-label-sm ${choisies.includes(c) ? 'bg-primary-soft text-on-primary-soft ring-1 ring-inset ring-primary' : 'bg-surface-muted text-on-surface-muted hover:bg-outline'}`}
              >
                {c}
              </button>
            ))}
          </div>
          <div className="flex flex-wrap items-center gap-4">
            <label className="inline-flex items-center gap-2 text-body-sm text-text-secondary cursor-pointer">
              <input type="checkbox" checked={afficherPostulees} onChange={(e) => definir('postulees')(e.target.checked ? '1' : '')} />
              Afficher les offres déjà postulées{!afficherPostulees && masquees > 0 ? ` (${masquees} masquée${masquees > 1 ? 's' : ''})` : ''}
            </label>
            <span role="status" className="text-body-sm text-text-muted tabular-nums">
              {resultats.length} offre{resultats.length > 1 ? 's' : ''} disponible{resultats.length > 1 ? 's' : ''}
            </span>
          </div>
        </div>
      </Carte>

      {resultats.length ? (
        <section aria-label="Offres" className="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-3 gap-6">
          {resultats.slice((page - 1) * PAR_PAGE, page * PAR_PAGE).map((o) => <CarteOffre key={o.id} offre={o} postulee={deja.has(o.id)} />)}
        </section>
      ) : (
        <Carte as="div">
          <Vide titre="Aucune offre ne correspond à vos critères">
            <Bouton variante="secondaire" className="mt-2" onClick={() => setParams({}, { replace: true })}>Effacer les filtres</Bouton>
          </Vide>
        </Carte>
      )}

      {pages > 1 && (
        <Pagination
          page={page} pages={pages} total={resultats.length} parPage={PAR_PAGE} nom="offres"
          onChange={(p) => { setPage(p); window.scrollTo({ top: 0 }); }}
        />
      )}
    </Page>
  );
}
