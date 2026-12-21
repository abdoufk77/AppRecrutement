import { useEffect, useState } from 'react';
import { CircleCheck, Mail, MapPin, Phone } from 'lucide-react';
import LayoutPublic from '../../components/LayoutPublic';
import { Alerte, Bouton, Carte, Champ, IconeFond, lireFormulaire, Saisie, Selection, ZoneTexte } from '../../components/ui';
import { useStore } from '../../context/StoreContext';
import { CONTACT } from '../../data/constantes';
import { nomComplet } from '../../lib/format';

const SUJETS = ['Question générale', 'Ouvrir un compte recruteur', 'Problème technique', 'Partenariat école ou entreprise'];

export default function Contact() {
  const { utilisateur, envoyerMessage } = useStore();
  const [envoye, setEnvoye] = useState(false);
  useEffect(() => { document.title = 'Contact — RecruitAI'; }, []);

  const soumettre = async (e) => {
    e.preventDefault();
    if (await envoyerMessage(lireFormulaire(e.currentTarget))) setEnvoye(true);
  };

  const coordonnees = [
    { icone: Mail, titre: 'E-mail', valeur: CONTACT.email, href: `mailto:${CONTACT.email}` },
    { icone: Phone, titre: 'Téléphone', valeur: CONTACT.telephone, href: `tel:${CONTACT.telephone.replaceAll(' ', '')}` },
    { icone: MapPin, titre: 'Adresse', valeur: CONTACT.adresse },
  ];

  return (
    <LayoutPublic>
      <div className="max-w-7xl mx-auto px-4 sm:px-6 py-12 grid grid-cols-1 lg:grid-cols-12 gap-8 lg:gap-12 items-start">
        <div className="lg:col-span-5 flex flex-col gap-8">
          <div>
            <h1 className="text-display-lg-mobile md:text-display-lg text-on-surface">Contactez-nous</h1>
            <p className="mt-4 text-body-lg text-text-secondary">Une question sur la plateforme, un compte recruteur à ouvrir ou un problème à signaler ? Écrivez-nous.</p>
          </div>
          <address className="not-italic flex flex-col gap-5">
            {coordonnees.map(({ icone, titre, valeur, href }) => (
              <div key={titre} className="flex items-center gap-4">
                <IconeFond icone={icone} />
                <div className="min-w-0">
                  <p className="text-label-sm text-text-muted">{titre}</p>
                  {href ? <a href={href} className="text-body-md text-on-surface hover:text-primary break-words">{valeur}</a> : <p className="text-body-md text-on-surface">{valeur}</p>}
                </div>
              </div>
            ))}
          </address>
        </div>

        <Carte className="lg:col-span-7 p-6 sm:p-8">
          {envoye ? (
            <div className="flex flex-col items-start gap-5">
              <Alerte ton="succes" icone={CircleCheck} titre="Message envoyé" role="status">
                Merci, votre message a été transmis aux administrateurs de RecruitAI.
              </Alerte>
              <Bouton variante="secondaire" onClick={() => setEnvoye(false)}>Envoyer un autre message</Bouton>
            </div>
          ) : (
            <form onSubmit={soumettre} className="flex flex-col gap-4">
              <h2 className="text-title-lg text-on-surface">Envoyer un message</h2>
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                <Champ label="Nom complet"><Saisie name="nom" required maxLength={80} autoComplete="name" defaultValue={utilisateur ? nomComplet(utilisateur) : ''} /></Champ>
                <Champ label="Adresse e-mail"><Saisie type="email" name="email" required autoComplete="email" defaultValue={utilisateur?.email} /></Champ>
              </div>
              <Champ label="Sujet"><Selection name="sujet" options={SUJETS} /></Champ>
              <Champ label="Message"><ZoneTexte name="message" required maxLength={2000} rows={6} placeholder="Décrivez votre demande..." /></Champ>
              <Bouton type="submit" taille="lg" className="self-start">Envoyer le message</Bouton>
            </form>
          )}
        </Carte>
      </div>
    </LayoutPublic>
  );
}
