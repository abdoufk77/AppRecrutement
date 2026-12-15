import { useRef, useState } from 'react';
import { Camera, Pen, Plus, Trash2 } from 'lucide-react';
import { Page } from '../../components/Layouts';
import { Bouton, BoutonIcone, Carte, Champ, Etiquettes, lireFormulaire, Modale, Saisie, ZoneTexte } from '../../components/ui';
import { useCandidat } from '../../context/StoreContext';
import { initiales, nomComplet } from '../../lib/format';

/** Champs demandés pour chaque rubrique : [nom, libellé, obligatoire, exemple]. */
const RUBRIQUES = {
  formations: {
    titre: 'Formation', ajout: 'Ajouter une formation',
    champs: [['titre', 'Diplôme ou cycle', true, 'Cycle Ingénieur — Génie Logiciel'], ['periode', 'Période', true, '2023–2026'], ['lieu', 'Établissement', true, 'ENSIAS, Rabat']],
  },
  experiences: {
    titre: 'Expérience professionnelle', ajout: 'Ajouter une expérience',
    champs: [['titre', 'Poste', true, 'Stagiaire Développeur'], ['periode', 'Période', true, 'Juil–Août 2025'], ['lieu', 'Entreprise et ville', true, 'Maroc Digital Lab • Rabat'], ['description', 'Missions', false, '']],
  },
  projets: {
    titre: 'Projets académiques', ajout: 'Ajouter un projet',
    champs: [['titre', 'Nom du projet', true, 'Plateforme de gestion des PFE'], ['description', 'Description', true, '']],
  },
};

/** Réduit l'image avant de la conserver dans le navigateur. */
async function reduirePhoto(fichier) {
  const image = await createImageBitmap(fichier);
  const cote = Math.min(image.width, image.height);
  const toile = document.createElement('canvas');
  toile.width = toile.height = 160;
  toile.getContext('2d').drawImage(image, (image.width - cote) / 2, (image.height - cote) / 2, cote, cote, 0, 0, 160, 160);
  return toile.toDataURL('image/jpeg', 0.85);
}

function Rubrique({ cle, elements, onAjouter, onSupprimer }) {
  return (
    <Carte className="p-6 flex flex-col gap-4">
      <div className="flex items-center justify-between gap-2">
        <h3 className="text-title-md text-on-surface">{RUBRIQUES[cle].titre}</h3>
        <button type="button" onClick={onAjouter} className="inline-flex items-center gap-1 rounded text-label-md text-primary hover:underline">
          <Plus className="w-4 h-4" aria-hidden="true" />Ajouter
        </button>
      </div>
      {elements.length === 0 && <p className="text-body-sm text-text-muted">Rien n'est encore renseigné.</p>}
      {elements.map((e, i) => (
        <div key={`${e.titre}-${i}`} className="p-3.5 rounded border border-outline bg-background flex items-start justify-between gap-2">
          <div className="flex-1 min-w-0">
            <div className="flex flex-wrap items-center justify-between gap-x-2">
              <span className="text-label-lg text-on-surface">{e.titre}</span>
              {e.periode && <span className="text-body-sm text-text-muted tabular-nums">{e.periode}</span>}
            </div>
            {e.lieu && <p className="text-body-sm text-text-secondary">{e.lieu}</p>}
            {e.description && <p className="text-body-sm text-text-muted mt-1">{e.description}</p>}
          </div>
          <BoutonIcone icone={Trash2} label={`Supprimer ${e.titre}`} onClick={() => onSupprimer(i)} />
        </div>
      ))}
    </Carte>
  );
}

export default function MonProfil() {
  const { utilisateur, utilisateurs, profil, majProfil, modifierUtilisateur, notifier } = useCandidat();
  const [modale, setModale] = useState(null);
  const [erreurEmail, setErreurEmail] = useState(null);
  const photo = useRef(null);
  const maj = (patch, message) => {
    majProfil(utilisateur.id, patch);
    notifier(message);
  };

  const enregistrer = (e) => {
    e.preventDefault();
    const { prenom, nom, email, ...reste } = lireFormulaire(e.currentTarget);
    const pris = utilisateurs.some((u) => u.id !== utilisateur.id && u.email.toLowerCase() === email.toLowerCase());
    setErreurEmail(pris ? 'Cette adresse est déjà utilisée.' : null);
    if (pris) return;
    modifierUtilisateur(utilisateur.id, { prenom, nom, email });
    maj(reste, 'Profil enregistré');
  };

  const changerPhoto = async (e) => {
    const fichier = e.target.files[0];
    e.target.value = '';
    if (!fichier) return;
    try {
      maj({ photo: await reduirePhoto(fichier) }, 'Photo mise à jour');
    } catch {
      notifier("Cette image n'a pas pu être lue");
    }
  };

  const validerModale = (e) => {
    e.preventDefault();
    const donnees = lireFormulaire(e.currentTarget);
    if (modale === 'competences') {
      const competences = [...new Set(donnees.competences.split(',').map((c) => c.trim()).filter(Boolean))];
      maj({ competences }, 'Compétences mises à jour');
    } else {
      maj({ [modale]: [...profil[modale], donnees] }, 'Profil mis à jour');
    }
    setModale(null);
  };

  const rubrique = (cle) => (
    <Rubrique
      cle={cle}
      elements={profil[cle]}
      onAjouter={() => setModale(cle)}
      onSupprimer={(i) => maj({ [cle]: profil[cle].filter((_, k) => k !== i) }, 'Élément supprimé')}
    />
  );

  return (
    <Page titre="Mon profil" largeur="5xl">
      <Carte className="p-6 flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div className="flex items-center gap-4">
          {profil.photo ? (
            <img src={profil.photo} alt="" className="w-16 h-16 rounded-full object-cover shrink-0" />
          ) : (
            <span className="inline-flex items-center justify-center w-16 h-16 rounded-full bg-primary-soft text-on-primary-soft text-headline-md shrink-0">{initiales(utilisateur)}</span>
          )}
          <div>
            <h2 className="text-headline-md text-on-surface">{nomComplet(utilisateur)}</h2>
            <p className="text-body-md text-text-secondary">{profil.titre || 'Titre à compléter'}</p>
            <p className="text-body-sm text-text-muted">{[profil.ville && `${profil.ville}, Maroc`, profil.disponibilite].filter(Boolean).join(' • ')}</p>
          </div>
        </div>
        <Bouton variante="secondaire" icone={Camera} onClick={() => photo.current.click()}>Changer la photo</Bouton>
        <input ref={photo} type="file" accept="image/*" hidden onChange={changerPhoto} />
      </Carte>

      <form onSubmit={enregistrer}>
        <Carte className="p-6 flex flex-col gap-5">
          <div className="flex items-center justify-between gap-3">
            <h3 className="text-title-lg text-on-surface">Informations personnelles & coordonnées</h3>
            <Bouton type="submit">Enregistrer</Bouton>
          </div>
          <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
            <Champ label="Prénom"><Saisie name="prenom" required defaultValue={utilisateur.prenom} /></Champ>
            <Champ label="Nom"><Saisie name="nom" required defaultValue={utilisateur.nom} /></Champ>
            <Champ label="E-mail" erreur={erreurEmail}><Saisie type="email" name="email" required defaultValue={utilisateur.email} /></Champ>
            <Champ label="Téléphone"><Saisie type="tel" name="telephone" defaultValue={profil.telephone} placeholder="+212 6 00 00 00 00" /></Champ>
            <Champ label="Ville"><Saisie name="ville" defaultValue={profil.ville} /></Champ>
            <Champ label="Profil GitHub / LinkedIn"><Saisie type="url" name="lien" defaultValue={profil.lien} placeholder="https://" /></Champ>
            <Champ label="Titre du profil"><Saisie name="titre" defaultValue={profil.titre} placeholder="Élève-ingénieur(e) en Génie Logiciel — ENSIAS" /></Champ>
            <Champ label="Disponibilité"><Saisie name="disponibilite" defaultValue={profil.disponibilite} placeholder="Disponible pour un stage PFE (6 mois)" /></Champ>
          </div>
        </Carte>
      </form>

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6 items-start">
        {rubrique('formations')}
        {rubrique('experiences')}
        <Carte className="p-6 flex flex-col gap-4">
          <div className="flex items-center justify-between gap-2">
            <h3 className="text-title-md text-on-surface">Compétences techniques</h3>
            <button type="button" onClick={() => setModale('competences')} className="inline-flex items-center gap-1 rounded text-label-md text-primary hover:underline">
              <Pen className="w-4 h-4" aria-hidden="true" />Modifier
            </button>
          </div>
          {profil.competences.length ? <Etiquettes items={profil.competences} /> : <p className="text-body-sm text-text-muted">Rien n'est encore renseigné.</p>}
        </Carte>
        {rubrique('projets')}
      </div>

      {modale && (
        <Modale titre={modale === 'competences' ? 'Modifier les compétences' : RUBRIQUES[modale].ajout} onFermer={() => setModale(null)}>
          <form onSubmit={validerModale} className="flex flex-col gap-4">
            {modale === 'competences' ? (
              <Champ label="Compétences (séparées par des virgules)"><ZoneTexte name="competences" autoFocus defaultValue={profil.competences.join(', ')} /></Champ>
            ) : (
              RUBRIQUES[modale].champs.map(([nom, label, requis, exemple]) => (
                <Champ key={nom} label={requis ? label : `${label} (optionnel)`}>
                  {nom === 'description' ? <ZoneTexte name={nom} required={requis} rows={3} /> : <Saisie name={nom} required={requis} placeholder={exemple && `Ex. ${exemple}`} />}
                </Champ>
              ))
            )}
            <div className="flex justify-end gap-3 pt-2">
              <Bouton variante="secondaire" onClick={() => setModale(null)}>Annuler</Bouton>
              <Bouton type="submit">Enregistrer</Bouton>
            </div>
          </form>
        </Modale>
      )}
    </Page>
  );
}
