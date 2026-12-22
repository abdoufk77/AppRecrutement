import { useState } from 'react';
import { useStore } from '../context/StoreContext';
import { TYPES_EVENEMENT } from '../api/mappers';
import { Bouton, Champ, lireFormulaire, Modale, Saisie, Selection, ZoneTexte } from './ui';

/** Création d'un événement, ou modification si `evenement` est fourni (administrateur). */
export default function ModaleEvenement({ evenement, onFermer }) {
  const { ajouterEvenement, modifierEvenement, notifier } = useStore();
  const [enLigne, setEnLigne] = useState(evenement?.enLigne ?? false);

  const soumettre = async (e) => {
    e.preventDefault();
    const infos = lireFormulaire(e.currentTarget);
    const donnees = {
      titre: infos.titre,
      organisateur: infos.organisateur,
      typeCode: infos.typeCode,
      date: infos.date,
      enLigne,
      lieuSaisi: infos.lieu ?? '',
      description: infos.description,
    };
    const ok = evenement ? await modifierEvenement(evenement.id, donnees) : await ajouterEvenement(donnees);
    if (ok) notifier(evenement ? 'Événement mis à jour' : 'Événement ajouté');
    onFermer();
  };

  return (
    <Modale large titre={evenement ? "Modifier l'événement" : 'Ajouter un événement'} onFermer={onFermer}>
      <form onSubmit={soumettre} className="flex flex-col gap-4">
        <Champ label="Titre"><Saisie name="titre" required maxLength={200} defaultValue={evenement?.titre} /></Champ>
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
          <Champ label="Organisateur"><Saisie name="organisateur" required maxLength={150} defaultValue={evenement?.organisateur} /></Champ>
          <Champ label="Type"><Selection name="typeCode" options={TYPES_EVENEMENT} defaultValue={evenement?.typeCode ?? 'FORUM'} /></Champ>
        </div>
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
          <Champ label="Date et heure"><Saisie type="datetime-local" name="date" required defaultValue={evenement?.date} /></Champ>
          <Champ label={enLigne ? 'Lien ou plateforme (facultatif)' : 'Lieu'}>
            <Saisie name="lieu" required={!enLigne} maxLength={200} defaultValue={evenement?.lieuSaisi === 'En ligne' ? '' : evenement?.lieuSaisi} placeholder={enLigne ? 'Ex. Microsoft Teams' : 'Ex. Casablanca, Technopark'} />
          </Champ>
        </div>
        <label className="flex items-center gap-2 text-body-md text-on-surface">
          <input type="checkbox" checked={enLigne} onChange={(e) => setEnLigne(e.target.checked)} className="w-4 h-4 accent-primary" />
          Événement en ligne
        </label>
        <Champ label="Description"><ZoneTexte name="description" defaultValue={evenement?.description} /></Champ>
        <div className="flex justify-end gap-3 pt-2">
          <Bouton variante="secondaire" onClick={onFermer}>Annuler</Bouton>
          <Bouton type="submit">{evenement ? 'Enregistrer' : "Ajouter l'événement"}</Bouton>
        </div>
      </form>
    </Modale>
  );
}
