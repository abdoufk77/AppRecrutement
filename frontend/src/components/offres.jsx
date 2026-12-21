import { Link } from 'react-router-dom';
import { Calendar, Clock } from 'lucide-react';
import { Badge, Bouton, Carte, Champ, Etiquettes, lireFormulaire, Saisie, Selection, ZoneTexte } from './ui';
import { CONTRATS, DOMAINES, NIVEAUX, VILLES } from '../data/constantes';
import { ajouterJours, formatDate, isoJour } from '../lib/format';
import { usePrefixeOffres } from '../lib/prefixe';

export function CarteOffre({ offre, compacte = false, postulee = false }) {
  const prefixe = usePrefixeOffres();
  return (
    <Carte as="article" className="h-full p-5 flex flex-col justify-between gap-4">
      <div className="flex flex-col gap-3">
        <div className="flex items-start justify-between gap-3">
          <div>
            <h3 className="text-title-md text-on-surface">{offre.titre}</h3>
            <p className="text-body-sm text-text-secondary">{offre.entreprise} • {offre.ville}</p>
          </div>
          <div className="flex flex-col items-end gap-1.5 shrink-0">
            <Badge className="py-1">{offre.contrat}</Badge>
            {postulee && <Badge ton="succes" className="py-1">✓ Déjà postulé</Badge>}
          </div>
        </div>
        {!compacte && (
          <div className="flex flex-wrap items-center gap-4 text-body-sm text-text-muted">
            <span className="inline-flex items-center gap-1.5"><Clock className="w-4 h-4" aria-hidden="true" />{offre.duree}</span>
            <span className="inline-flex items-center gap-1.5 tabular-nums"><Calendar className="w-4 h-4" aria-hidden="true" />{formatDate(offre.publication)}</span>
          </div>
        )}
        <Etiquettes petites items={offre.tags ?? offre.competences.slice(0, 3)} />
      </div>
      <div className="pt-3 border-t border-outline flex items-center justify-between gap-2">
        <span className="text-body-sm text-text-muted tabular-nums">
          {postulee ? 'Vous avez déjà postulé' : compacte ? `Durée : ${offre.duree}` : `Limite : ${formatDate(offre.limite)}`}
        </span>
        <Bouton to={`${prefixe}/offres/${offre.id}`}>Voir l'offre</Bouton>
      </div>
    </Carte>
  );
}

export const LienOffre = ({ to, titre, detail }) => (
  <Link to={to} className="p-3.5 rounded border border-outline hover:border-primary flex flex-col gap-1">
    <span className="text-label-lg text-on-surface">{titre}</span>
    <span className="text-body-sm text-text-secondary tabular-nums">{detail}</span>
  </Link>
);

const enListe = (texte, separateur) => texte.split(separateur).map((s) => s.replace(/^\s*[-•]\s*/, '').trim()).filter(Boolean);

/**
 * Formulaire commun à la création et à la modification.
 * `actions` affiche les boutons ; le bouton cliqué est transmis à onEnregistrer via son attribut value.
 */
export function FormulaireOffre({ offre = {}, entreprise, onEnregistrer, actions }) {
  const soumettre = (e) => {
    e.preventDefault();
    const { competences, responsabilites, ...reste } = lireFormulaire(e.currentTarget);
    onEnregistrer(
      { ...reste, competences: enListe(competences, ','), responsabilites: enListe(responsabilites, '\n'), tags: undefined },
      e.nativeEvent.submitter?.value,
    );
  };
  return (
    <form onSubmit={soumettre}>
      <Carte as="div" className="p-6 flex flex-col gap-6">
        <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
          <Champ label="Intitulé du poste" className="md:col-span-2">
            <Saisie name="titre" required defaultValue={offre.titre} placeholder="Ex. Stage PFE — Développeur Full-Stack React / Spring Boot" />
          </Champ>
          <Champ label="Entreprise"><Saisie name="entreprise" required defaultValue={offre.entreprise ?? entreprise} /></Champ>
          <Champ label="Ville"><Selection name="ville" options={VILLES} defaultValue={offre.ville} /></Champ>
          <Champ label="Type de contrat"><Selection name="contrat" options={CONTRATS} defaultValue={offre.contrat} /></Champ>
          <Champ label="Domaine"><Selection name="domaine" options={DOMAINES} defaultValue={offre.domaine} /></Champ>
          <Champ label="Durée"><Saisie name="duree" required defaultValue={offre.duree} placeholder="Ex. 6 mois" /></Champ>
          <Champ label="Niveau d'études"><Selection name="niveau" options={NIVEAUX} defaultValue={offre.niveau} /></Champ>
          <Champ label="Date limite de candidature">
            <Saisie type="date" name="limite" required min={offre.id ? undefined : isoJour()} defaultValue={offre.limite ?? ajouterJours(isoJour(), 15)} className="tabular-nums" />
          </Champ>
          <Champ label="Compétences requises (séparées par des virgules)" className="md:col-span-2">
            <Saisie name="competences" required defaultValue={offre.competences?.join(', ')} placeholder="Java 17, Spring Boot, React, PostgreSQL, Docker" />
          </Champ>
          <Champ label="Description du poste" className="md:col-span-2">
            <ZoneTexte name="description" defaultValue={offre.description} placeholder="Décrivez le contexte du projet, l'équipe et les objectifs du poste..." />
          </Champ>
          <Champ label="Responsabilités (une par ligne)" className="md:col-span-2">
            <ZoneTexte name="responsabilites" defaultValue={offre.responsabilites?.map((r) => `- ${r}`).join('\n')} placeholder="Listez les principales missions confiées au candidat..." />
          </Champ>
        </div>
        <div className="pt-4 border-t border-outline flex flex-wrap items-center justify-end gap-3">{actions}</div>
      </Carte>
    </form>
  );
}
