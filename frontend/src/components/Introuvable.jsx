import { Page } from './Layouts';
import { Bouton, Carte, Vide } from './ui';

export default function Introuvable({ titre, retour, label }) {
  return (
    <Page titre={titre} largeur="4xl">
      <Carte as="div">
        <Vide titre="Cet élément n'existe pas ou a été supprimé">
          <Bouton to={retour} variante="secondaire" className="mt-2">{label}</Bouton>
        </Vide>
      </Carte>
    </Page>
  );
}
