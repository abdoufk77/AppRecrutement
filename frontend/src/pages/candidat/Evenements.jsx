import { useState } from 'react';
import { Calendar, MapPin, Video } from 'lucide-react';
import { Page } from '../../components/Layouts';
import { Badge, Bouton, Carte, Modale } from '../../components/ui';
import { useStore } from '../../context/StoreContext';
import { formatDateHeure, isoMaintenant } from '../../lib/format';

const Infos = ({ evenement: e }) => {
  const Lieu = e.enLigne ? Video : MapPin;
  return (
    <div className="flex flex-wrap items-center gap-4 text-text-muted text-body-sm">
      <span className="inline-flex items-center gap-1.5 tabular-nums"><Calendar className="w-4 h-4" aria-hidden="true" />{formatDateHeure(e.date, ' • ')}</span>
      <span className="inline-flex items-center gap-1.5"><Lieu className="w-4 h-4" aria-hidden="true" />{e.lieu}</span>
    </div>
  );
};

export default function Evenements() {
  const { evenements, inscriptions, utilisateur, basculerInscription, notifier } = useStore();
  const [id, setId] = useState(null);
  const passe = (e) => e.date < isoMaintenant();
  const inscrit = (e) => Boolean(utilisateur) && (inscriptions[utilisateur.id] ?? []).includes(e.id);
  const tries = [...evenements].sort((a, b) => passe(a) - passe(b) || a.date.localeCompare(b.date));
  const choisi = evenements.find((e) => e.id === id);

  return (
    <Page titre="Événements">
      <div>
        <h2 className="text-headline-md text-on-surface">Événements de recrutement</h2>
        <p className="text-body-md text-text-secondary">Rencontrez les recruteurs et découvrez les forums stages PFE au Maroc.</p>
      </div>
      <section className="grid grid-cols-1 md:grid-cols-2 gap-6">
        {tries.map((e) => (
          <Carte as="article" key={e.id} className="p-6 flex flex-col justify-between gap-4">
            <div className="flex flex-col gap-3">
              <div className="flex items-start justify-between gap-3">
                <div>
                  <h3 className="text-title-md text-on-surface">{e.titre}</h3>
                  <p className="text-body-sm text-text-secondary">Organisé par {e.organisateur}</p>
                </div>
                <Badge className="shrink-0">{e.type}</Badge>
              </div>
              <Infos evenement={e} />
              <p className="text-body-md text-text-secondary">{e.description}</p>
            </div>
            <div className="pt-3 border-t border-outline flex items-center justify-between gap-3">
              <span>{passe(e) ? <Badge ton="neutre">Terminé</Badge> : inscrit(e) && <Badge ton="succes">Inscription confirmée</Badge>}</span>
              <Bouton aria-label={`Voir les détails : ${e.titre}`} onClick={() => setId(e.id)}>Voir les détails</Bouton>
            </div>
          </Carte>
        ))}
      </section>

      {choisi && (
        <Modale titre={choisi.titre} onFermer={() => setId(null)}>
          <p className="text-body-sm text-text-secondary">Organisé par {choisi.organisateur}</p>
          <Infos evenement={choisi} />
          <p className="text-body-md text-text-secondary">{choisi.description}</p>
          <div className="flex flex-wrap justify-end gap-3 pt-2">
            <Bouton variante="secondaire" onClick={() => setId(null)}>Fermer</Bouton>
            {!utilisateur ? (
              // Consulter est libre ; s'inscrire demande une connexion
              <Bouton to="/connexion/candidat" state={{ retour: '/candidat/evenements' }} disabled={passe(choisi)}>Se connecter pour s'inscrire</Bouton>
            ) : utilisateur.role !== 'candidat' ? null : (
            <Bouton
              disabled={passe(choisi)}
              variante={inscrit(choisi) ? 'secondaire' : 'primaire'}
              onClick={() => {
                notifier(inscrit(choisi) ? 'Inscription annulée' : 'Inscription confirmée');
                basculerInscription(utilisateur.id, choisi.id);
                setId(null);
              }}
            >
              {passe(choisi) ? 'Événement terminé' : inscrit(choisi) ? "Annuler l'inscription" : "S'inscrire"}
            </Bouton>
            )}
          </div>
        </Modale>
      )}
    </Page>
  );
}
