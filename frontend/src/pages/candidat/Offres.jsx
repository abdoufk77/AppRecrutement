import { useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { Page } from '../../components/Layouts';
import { CarteOffre } from '../../components/offres';
import { Bouton, Carte, Pagination, Recherche, Selection, Vide } from '../../components/ui';
import { useCandidat } from '../../context/StoreContext';
import { CONTRATS, DOMAINES, VILLES } from '../../data/constantes';
import { cleCompetence, memeCompetence } from '../../lib/competences';
import { correspond } from '../../lib/format';

const PAR_PAGE = 6;
const MAX_COMPETENCES = 14;
const TRIS = [['recentes', 'Plus récentes'], ['limite', 'Date limite proche'], ['pertinence', 'Pertinence (compétences)']];
const unique = (liste) => [...new Set(liste.filter(Boolean))];

/** Les filtres sont conservés dans l'adresse : une recherche peut être partagée ou retrouvée. */
export default function Offres() {
  const { offres, estOuverte, mesCandidatures } = useCandidat();
  const [params, setParams] = useSearchParams();
  const [page, setPage] = useState(1);

  const filtre = (cle) => params.get(cle) ?? '';
  const choisies = params.getAll('competence');
  const tri = filtre('tri') || 'recentes';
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
  const ouvertes = offres.filter(estOuverte);
  const aCompetence = (o, c) => o.competences.some((x) => memeCompetence(x, c));
  const toutes = ouvertes
    .filter(
      (o) =>
        (!filtre('ville') || o.ville === filtre('ville')) &&
        (!filtre('contrat') || o.contrat === filtre('contrat')) &&
        (!filtre('domaine') || o.domaine === filtre('domaine')) &&
        choisies.every((c) => aCompetence(o, c)) &&
        correspond(filtre('q'), o.titre, o.entreprise, o.ville, o.domaine, ...o.competences),
    )
    .sort((a, b) => {
      if (tri === 'limite') return String(a.limite ?? '9999').localeCompare(String(b.limite ?? '9999'));
      if (tri === 'pertinence' && choisies.length) return b.competences.length - a.competences.length;
      return String(b.publication ?? '').localeCompare(String(a.publication ?? ''));
    });
  // Compétences proposées : celles des offres ouvertes, les plus fréquentes d'abord, avec le nombre d'offres.
  const frequences = new Map();
  ouvertes.forEach((o) => o.competences.forEach((c) => {
    const cle = cleCompetence(c);
    frequences.set(cle, { libelle: frequences.get(cle)?.libelle ?? c, nb: (frequences.get(cle)?.nb ?? 0) + 1 });
  }));
  const proposees = [...frequences.values()].sort((x, y) => y.nb - x.nb || x.libelle.localeCompare(y.libelle)).slice(0, MAX_COMPETENCES);
  choisies.forEach((c) => { if (!proposees.some((p) => memeCompetence(p.libelle, c))) proposees.push({ libelle: c, nb: 0 }); });
  const villes = unique([...VILLES, ...ouvertes.map((o) => o.ville)]);
  const contrats = unique([...CONTRATS, ...ouvertes.map((o) => o.contrat)]);
  const domaines = unique([...DOMAINES, ...ouvertes.map((o) => o.domaine)]);
  const filtresActifs = ['q', 'ville', 'contrat', 'domaine'].some((k) => filtre(k)) || choisies.length > 0;
  // Par défaut, les offres déjà postulées sont masquées (un interrupteur permet de les revoir, avec un badge).
  const resultats = afficherPostulees ? toutes : toutes.filter((o) => !deja.has(o.id));
  const masquees = toutes.length - resultats.length;
  const pages = Math.max(1, Math.ceil(resultats.length / PAR_PAGE));

  return (
    <Page titre="Offres">
      <Carte className="p-5 flex flex-col gap-4">
        <div className="grid grid-cols-1 md:grid-cols-12 gap-3">
          <Recherche valeur={filtre('q')} onChange={definir('q')} label="Rechercher par titre ou mot-clé" placeholder="Rechercher par intitulé, entreprise ou mot-clé..." className="md:col-span-12 xl:col-span-5" />
          <Selection aria-label="Ville" vide="Ville (Toutes)" options={villes} value={filtre('ville')} onChange={definir('ville')} className="md:col-span-4 xl:col-span-2" />
          <Selection aria-label="Type de contrat" vide="Contrat (Tous)" options={contrats} value={filtre('contrat')} onChange={definir('contrat')} className="md:col-span-4 xl:col-span-2" />
          <Selection aria-label="Domaine" vide="Domaine (Tous)" options={domaines} value={filtre('domaine')} onChange={definir('domaine')} className="md:col-span-4 xl:col-span-3" />
        </div>
        <div className="flex flex-wrap items-center justify-between gap-3 pt-3 border-t border-outline">
          <div className="flex flex-wrap items-center gap-2">
            <span className="text-label-sm text-text-secondary">Compétences :</span>
            {proposees.map(({ libelle: c, nb }) => {
              const actif = choisies.some((x) => memeCompetence(x, c));
              return (
                <button
                  key={c}
                  type="button"
                  aria-pressed={actif}
                  onClick={() => basculer(choisies.find((x) => memeCompetence(x, c)) ?? c)}
                  className={`px-2.5 py-1 rounded-full text-label-sm inline-flex items-center gap-1.5 ${actif ? 'bg-primary-soft text-on-primary-soft ring-1 ring-inset ring-primary' : 'bg-surface-muted text-on-surface-muted hover:bg-outline'}`}
                >
                  {c}
                  <span className="text-text-muted tabular-nums">{nb}</span>
                </button>
              );
            })}
            {!proposees.length && <span className="text-body-sm text-text-muted">Aucune compétence renseignée</span>}
          </div>
          <div className="flex flex-wrap items-center gap-4">
            <Selection aria-label="Trier par" options={TRIS} value={tri} onChange={definir('tri')} className="w-52" />
            {filtresActifs && (
              <Bouton variante="secondaire" taille="sm" onClick={() => setParams(tri !== 'recentes' ? { tri } : {}, { replace: true })}>Effacer les filtres</Bouton>
            )}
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
