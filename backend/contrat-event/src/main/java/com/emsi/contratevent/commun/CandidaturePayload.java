package com.emsi.contratevent.commun;

import java.util.UUID;

/**
 * La candidature « figée », identique dans tous les événements. Elle part incomplète et se remplit au fil du flux :
 * chaque service n'ajoute que ce qu'il possède. Les champs non encore connus valent null.
 * <ul>
 *   <li>candidat-service : id, candidat* (dont candidatKeycloakId, destinataire des notifications), offreId, cvId, message, dateCandidature, statut</li>
 *   <li>offre-service : offre*, recruteurId (événement candidature.offre.validee)</li>
 * </ul>
 * Un payload est un fait daté : on ne le modifie pas, on en produit une copie (méthodes avec...).
 */
public record CandidaturePayload(
        UUID id,
        UUID candidatId,
        String candidatKeycloakId,
        String candidatNom,
        String candidatPrenom,
        String candidatEmail,
        UUID offreId,
        String offreTitre,
        String offreEntreprise,
        String offreVille,
        String offreTypeContrat,
        String offreDateLimite,
        UUID recruteurId,
        UUID cvId,
        String message,
        String dateCandidature,
        String statut) {

    /** Copie immuable enrichie par offre-service. */
    public CandidaturePayload avecOffre(String titre, String entreprise, String ville, String typeContrat,
                                        String dateLimite, UUID recruteur) {
        return new CandidaturePayload(id, candidatId, candidatKeycloakId, candidatNom, candidatPrenom, candidatEmail,
                offreId, titre, entreprise, ville, typeContrat, dateLimite, recruteur,
                cvId, message, dateCandidature, statut);
    }

    /** Copie immuable avec le statut au moment de la publication. */
    public CandidaturePayload avecStatut(String nouveauStatut) {
        return new CandidaturePayload(id, candidatId, candidatKeycloakId, candidatNom, candidatPrenom, candidatEmail,
                offreId, offreTitre, offreEntreprise, offreVille, offreTypeContrat, offreDateLimite, recruteurId,
                cvId, message, dateCandidature, nouveauStatut);
    }
}
