package com.emsi.candidatservice.enums;

public enum StatutCandidature {
    SOUMISE,
    EN_ANALYSE,
    EN_EVALUATION,
    PRESELECTIONNEE,
    ACCEPTEE,
    REFUSEE;

    /** ACCEPTEE et REFUSEE sont des états finaux : plus aucun changement n'est possible ensuite. */
    public boolean estFinal() {
        return this == ACCEPTEE || this == REFUSEE;
    }
}
