package com.emsi.contratevent.commun;

/**
 * Noms des topics (imposés). Un nom dit ce qui s'est passé, jamais ce qu'il faut faire.
 * 3 partitions, clé Kafka = identifiant de la candidature (ou de l'offre pour offre.archivee).
 */
public final class Topics {

    // publiés par candidat-service
    public static final String CANDIDATURE_CREEE = "candidature.creee";
    public static final String CANDIDATURE_CONFIRMEE = "candidature.confirmee";
    public static final String CANDIDATURE_STATUT_MODIFIE = "candidature.statut.modifie";
    public static final String CANDIDATURE_ANNULEE = "candidature.annulee";

    // publiés par offre-service
    public static final String OFFRE_VALIDEE = "candidature.offre.validee";
    public static final String OFFRE_REFUSEE = "candidature.offre.refusee";
    public static final String OFFRE_ARCHIVEE = "offre.archivee";

    // publiés par ia-service
    public static final String ANALYSE_DEMARREE = "candidature.analyse.demarree";
    public static final String ANALYSE_TERMINEE = "candidature.analyse.terminee";
    public static final String ANALYSE_ECHOUEE = "candidature.analyse.echouee";

    private Topics() {
    }
}
