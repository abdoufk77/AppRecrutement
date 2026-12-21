import { useLocation } from 'react-router-dom';

/** Les pages d'offres existent en version publique (/offres) et dans l'espace candidat (/candidat/offres). */
export const usePrefixeOffres = () => (useLocation().pathname.startsWith('/candidat') ? '/candidat' : '');
