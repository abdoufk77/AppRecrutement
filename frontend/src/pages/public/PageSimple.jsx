import { useEffect } from 'react';
import { Bouton } from '../../components/ui';
import { Logo } from '../../components/Layouts';

export default function PageSimple({ titre, texte = 'Le texte de cette page reste à fournir.' }) {
  useEffect(() => { document.title = `${titre} — RecruitAI`; }, [titre]);
  return (
    <main className="min-h-screen max-w-md mx-auto px-6 py-16 flex flex-col items-start gap-4">
      <Logo />
      <h1 className="text-headline-lg text-on-surface mt-6">{titre}</h1>
      <p className="text-body-md text-text-secondary">{texte}</p>
      <Bouton to="/" variante="secondaire">Retour à l'accueil</Bouton>
    </main>
  );
}
