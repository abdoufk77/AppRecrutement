import { useEffect } from 'react';

/** Ferme un menu déroulant au clic à l'extérieur ou avec la touche Échap. */
export function useFermetureMenu(ref, ouvert, setOuvert) {
  useEffect(() => {
    if (!ouvert) return undefined;
    const fermer = (e) => {
      if (e.type === 'keydown' ? e.key === 'Escape' : !ref.current?.contains(e.target)) setOuvert(false);
    };
    document.addEventListener('mousedown', fermer);
    document.addEventListener('keydown', fermer);
    return () => {
      document.removeEventListener('mousedown', fermer);
      document.removeEventListener('keydown', fermer);
    };
  }, [ref, ouvert, setOuvert]);
}
