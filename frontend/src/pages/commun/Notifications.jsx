import { CheckCheck, CircleCheck, Mail, Star, UserPlus } from 'lucide-react';
import { Page } from '../../components/Layouts';
import { Bouton, Carte, IconeFond, Vide } from '../../components/ui';
import { useStore } from '../../context/StoreContext';
import { formatDateHeure } from '../../lib/format';

const TYPES = {
  statut: { icone: Star, ton: 'primaire' },
  candidature: { icone: UserPlus, ton: 'info' },
  compte: { icone: UserPlus, ton: 'info' },
  message: { icone: Mail, ton: 'primaire' },
  confirmation: { icone: CircleCheck, ton: 'succes' },
};

export default function Notifications() {
  const { utilisateur, notifications, marquerLue, toutMarquerLu } = useStore();
  const miennes = notifications.filter((n) => n.userId === utilisateur.id);
  return (
    <Page titre="Notifications" largeur="4xl">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h2 className="text-headline-md text-on-surface">Centre de notifications</h2>
          <p className="text-body-md text-text-secondary">Suivez les confirmations d'envoi, changements de statut et nouvelles candidatures.</p>
        </div>
        <Bouton variante="secondaire" icone={CheckCheck} disabled={miennes.every((n) => n.lue)} onClick={() => toutMarquerLu(utilisateur.id)}>Tout marquer comme lu</Bouton>
      </div>
      <Carte className="divide-y divide-outline overflow-hidden">
        {miennes.length === 0 && <Vide titre="Aucune notification" />}
        {miennes.map((n) => (
          <article key={n.id} className={`p-5 flex flex-col sm:flex-row items-start justify-between gap-x-4 gap-y-2 ${n.lue ? '' : 'bg-primary-soft/50'}`}>
            <div className="flex items-start gap-3">
              <IconeFond rond taille="sm" className="mt-0.5" {...TYPES[n.type]} />
              <div>
                <h3 className="flex items-center gap-2 text-label-lg text-on-surface">
                  {n.titre}
                  {!n.lue && <span role="img" aria-label="Non lu" className="w-2 h-2 rounded-full bg-primary shrink-0" />}
                </h3>
                <p className="text-body-md text-text-secondary mt-0.5 whitespace-pre-line break-words">{n.texte}</p>
                <p className="text-body-sm text-text-muted tabular-nums mt-1">{formatDateHeure(n.date)}</p>
              </div>
            </div>
            {n.lue ? (
              <span className="text-label-sm text-text-muted shrink-0 ml-11 sm:ml-0">Lu</span>
            ) : (
              <button type="button" onClick={() => marquerLue(n.id)} className="rounded text-label-sm text-primary hover:underline shrink-0 ml-11 sm:ml-0">Marquer comme lu</button>
            )}
          </article>
        ))}
      </Carte>
    </Page>
  );
}
