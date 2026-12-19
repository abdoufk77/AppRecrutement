package com.emsi.candidatservice.enums;

/**
 * Cycle de vie d'une candidature.
 * EN_ATTENTE_OFFRE : candidature créée, la saga valide encore l'offre et la réservation de l'analyse.
 * SOUMISE : la saga est terminée (offre valide, analyse prise en charge).
 * ANNULEE : saga échouée (offre refusée / analyse impossible), offre archivée ou retrait par le candidat.
 */
public enum StatutCandidature {
    EN_ATTENTE_OFFRE(0),
    SOUMISE(1),
    EN_ANALYSE(2),
    EN_EVALUATION(3),
    PRESELECTIONNEE(4),
    ACCEPTEE(5),
    REFUSEE(5),
    ANNULEE(6);

    private final int rang;

    StatutCandidature(int rang) {
        this.rang = rang;
    }

    /** Ordre dans le cycle de vie : un statut ne recule jamais (utilisé aussi par la vue CQRS). */
    public int rang() {
        return rang;
    }

    /** ACCEPTEE, REFUSEE et ANNULEE sont des états finaux : plus aucun changement n'est possible ensuite. */
    public boolean estFinal() {
        return this == ACCEPTEE || this == REFUSEE || this == ANNULEE;
    }
}
