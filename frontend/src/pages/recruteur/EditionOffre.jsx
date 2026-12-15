import { useNavigate, useParams } from 'react-router-dom';
import Introuvable from '../../components/Introuvable';
import { Page } from '../../components/Layouts';
import { FormulaireOffre } from '../../components/offres';
import { Bouton, FilAriane } from '../../components/ui';
import { useRecruteur } from '../../context/StoreContext';
import { isoJour } from '../../lib/format';

const LISTE = '/recruteur/offres';

export function CreerOffre() {
  const { utilisateur, creerOffre, notifier } = useRecruteur();
  const navigate = useNavigate();
  const enregistrer = (donnees, action) => {
    const brouillon = action === 'brouillon';
    creerOffre({ ...donnees, statut: brouillon ? 'Brouillon' : 'Publiée', publication: brouillon ? null : isoJour() });
    notifier(brouillon ? 'Brouillon enregistré' : 'Offre publiée');
    navigate(LISTE);
  };
  return (
    <Page titre="Créer une offre" largeur="4xl">
      <FilAriane items={[{ label: 'Mes offres', to: LISTE }, { label: 'Créer une offre' }]} />
      <FormulaireOffre
        entreprise={utilisateur.entreprise}
        onEnregistrer={enregistrer}
        actions={
          <>
            <Bouton type="submit" value="brouillon" variante="secondaire" taille="lg">Enregistrer le brouillon</Bouton>
            <Bouton type="submit" value="publier" taille="lg">Publier l'offre</Bouton>
          </>
        }
      />
    </Page>
  );
}

export function ModifierOffre() {
  const { id } = useParams();
  const { mesOffres, modifierOffre, notifier } = useRecruteur();
  const navigate = useNavigate();
  const offre = mesOffres.find((o) => o.id === id);
  if (!offre) return <Introuvable titre="Modifier l'offre" retour={LISTE} label="Retour à mes offres" />;

  const enregistrer = (donnees, action) => {
    const publier = action === 'publier' && { statut: 'Publiée', publication: isoJour() };
    modifierOffre(id, { ...donnees, ...publier });
    notifier(publier ? 'Offre publiée' : 'Modifications enregistrées');
    navigate(LISTE);
  };
  const brouillon = offre.statut === 'Brouillon';
  return (
    <Page titre="Modifier l'offre" largeur="4xl">
      <FilAriane items={[{ label: 'Mes offres', to: LISTE }, { label: offre.titre }]} />
      <FormulaireOffre
        key={id}
        offre={offre}
        onEnregistrer={enregistrer}
        actions={
          <>
            <Bouton to={LISTE} variante="secondaire" taille="lg">Annuler</Bouton>
            <Bouton type="submit" value="enregistrer" variante={brouillon ? 'secondaire' : 'primaire'} taille="lg">Enregistrer les modifications</Bouton>
            {brouillon && <Bouton type="submit" value="publier" taille="lg">Publier l'offre</Bouton>}
          </>
        }
      />
    </Page>
  );
}
