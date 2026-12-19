package com.emsi.iaservice.enums;

public enum StatutAnalyse {
    EN_ATTENTE,
    EN_COURS,
    TERMINEE,
    ECHEC,
    /** Compensation de la saga : la candidature a été annulée, l'analyse est abandonnée. */
    ANNULEE
}
