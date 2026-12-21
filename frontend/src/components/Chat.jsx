import { useEffect, useRef, useState } from 'react';
import { Plus, Send, Sparkles } from 'lucide-react';
import { useStore } from '../context/StoreContext';
import { initiales } from '../lib/format';
import { Bouton, Carte, IconeFond, Saisie } from './ui';

/** Affiche les passages **entre astérisques** en gras. */
const Riche = ({ children }) =>
  children.split('**').map((morceau, i) => (i % 2 ? <strong key={i} className="font-semibold">{morceau}</strong> : morceau));

function Bulle({ message, nom, moi }) {
  if (message.moi) {
    return (
      <li className="flex items-start justify-end gap-3">
        <p className="bg-primary text-on-primary rounded p-4 max-w-xl text-body-md break-words min-w-0">{message.texte}</p>
        <span className="inline-flex items-center justify-center w-8 h-8 rounded-full bg-primary-soft text-on-primary-soft text-label-sm shrink-0">{moi}</span>
      </li>
    );
  }
  return (
    <li className="flex items-start gap-3 max-w-2xl">
      <IconeFond icone={Sparkles} rond taille="sm" />
      <div className="bg-background border border-outline rounded p-4 flex flex-col gap-2 min-w-0">
        <span className="text-label-sm text-text-muted">{nom}</span>
        <p className="text-body-md text-on-surface"><Riche>{message.texte}</Riche></p>
        {message.points && (
          <ul className="list-disc pl-5 text-body-sm text-text-secondary flex flex-col gap-1">
            {message.points.map((p) => <li key={p}><Riche>{p}</Riche></li>)}
          </ul>
        )}
      </div>
    </li>
  );
}

export default function Chat({ nom, notice, accueil, exemple, questions, placeholder, repondre, repondreInitial }) {
  const { utilisateur } = useStore();
  const [messages, setMessages] = useState(() => [
    ...(accueil ? [accueil] : []),
    ...(exemple ? [{ moi: true, texte: exemple }, (repondreInitial ?? repondre)(exemple)] : []),
  ]);
  const [saisie, setSaisie] = useState('');
  const [attente, setAttente] = useState(false);
  const minuteur = useRef(null);
  const fil = useRef(null);

  const actif = useRef(true);
  useEffect(() => () => { actif.current = false; clearTimeout(minuteur.current); }, []);
  useEffect(() => {
    fil.current.scrollTop = fil.current.scrollHeight;
  }, [messages, attente]);

  const envoyer = (texte) => {
    const question = texte.trim();
    if (!question || attente) return;
    setMessages((m) => [...m, { moi: true, texte: question }]);
    setSaisie('');
    setAttente(true);
    const historique = messages.filter((m) => m.texte).slice(-8).map((m) => ({ role: m.moi ? 'user' : 'model', texte: m.texte }));
    // `repondre` peut être synchrone (réponses locales) ou asynchrone (API) ; on garde un délai minimal pour le confort.
    Promise.all([
      Promise.resolve().then(() => repondre(question, historique)).catch(() => ({ texte: "Désolé, une erreur est survenue. Réessayez dans un instant." })),
      new Promise((ok) => { minuteur.current = setTimeout(ok, 700); }),
    ]).then(([reponse]) => {
      if (!actif.current) return;
      setMessages((m) => [...m, reponse]);
      setAttente(false);
    });
  };

  const recommencer = () => {
    clearTimeout(minuteur.current);
    setAttente(false);
    setSaisie('');
    setMessages([accueil ?? { texte: 'Nouvelle conversation. Que souhaitez-vous savoir ?' }]);
  };

  return (
    <>
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
        <p className="text-body-sm text-text-secondary">{notice}</p>
        <Bouton variante="secondaire" icone={Plus} onClick={recommencer}>Nouvelle conversation</Bouton>
      </div>
      <Carte className="flex flex-col h-[calc(100vh-13rem)] min-h-[540px]">
        <ul ref={fil} aria-live="polite" className="flex-1 p-4 sm:p-6 flex flex-col gap-6 overflow-y-auto">
          {messages.map((m, i) => <Bulle key={i} message={m} nom={nom} moi={initiales(utilisateur)} />)}
          {attente && <Bulle message={{ texte: 'Rédaction en cours…' }} nom={nom} />}
        </ul>
        <div className="p-4 border-t border-outline bg-background rounded-b flex flex-col gap-3">
          <div className="flex flex-wrap gap-2">
            {questions.map((q) => (
              <button key={q} type="button" disabled={attente} onClick={() => envoyer(q)} className="px-3 py-1.5 rounded-full bg-surface border border-outline hover:border-primary text-on-surface text-label-sm text-left">
                {q}
              </button>
            ))}
          </div>
          <form className="flex items-center gap-2" onSubmit={(e) => { e.preventDefault(); envoyer(saisie); }}>
            <Saisie aria-label={`Message à ${nom}`} placeholder={placeholder} value={saisie} onChange={(e) => setSaisie(e.target.value)} />
            <Bouton type="submit" taille="lg" icone={Send} disabled={attente || !saisie.trim()}>Envoyer</Bouton>
          </form>
        </div>
      </Carte>
    </>
  );
}
