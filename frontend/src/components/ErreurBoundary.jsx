import { Component } from 'react';

/** Évite la page blanche : affiche l'erreur de rendu (message utile pour le diagnostic) au lieu de tout démonter. */
export default class ErreurBoundary extends Component {
  state = { erreur: null };

  static getDerivedStateFromError(erreur) {
    return { erreur };
  }

  componentDidCatch(erreur, info) {
    console.error('Erreur de rendu', erreur, info?.componentStack);
  }

  render() {
    const { erreur } = this.state;
    if (!erreur) return this.props.children;
    return (
      <main className="min-h-screen flex flex-col items-center justify-center gap-4 p-6 text-center">
        <h1 className="text-title-lg text-on-surface">Une erreur est survenue dans cette page</h1>
        <pre className="max-w-2xl whitespace-pre-wrap text-body-sm text-error bg-surface border border-outline rounded p-3 text-left">
          {String(erreur?.stack ?? erreur).split('\n').slice(0, 6).join('\n')}
        </pre>
        <button type="button" onClick={() => { window.location.href = '/'; }} className="px-4 py-2 rounded bg-primary text-on-primary text-label-md">
          Retour à l&apos;accueil
        </button>
      </main>
    );
  }
}
