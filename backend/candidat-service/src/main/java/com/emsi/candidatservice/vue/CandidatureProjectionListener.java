package com.emsi.candidatservice.vue;

import com.emsi.contratevent.candidat.CandidatureAnnuleeEvent;
import com.emsi.contratevent.candidat.CandidatureConfirmeeEvent;
import com.emsi.contratevent.candidat.StatutModifieEvent;
import com.emsi.contratevent.commun.Topics;
import com.emsi.contratevent.ia.AnalyseTermineeEvent;
import com.emsi.contratevent.offre.OffreValideeEvent;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/**
 * Projection CQRS : un groupe de consommateurs DÉDIÉ (« candidat-vue »), distinct de celui de la saga, pour que
 * la vue lise le même flux sans jamais perturber la saga. Ici aucune logique métier : seulement mettre la vue à jour.
 */
@Component
public class CandidatureProjectionListener {

    private static final String GROUPE = "candidat-vue";

    private final CandidatureVueService vueService;
    private final JsonMapper jsonMapper;

    public CandidatureProjectionListener(CandidatureVueService vueService, JsonMapper jsonMapper) {
        this.vueService = vueService;
        this.jsonMapper = jsonMapper;
    }

    @KafkaListener(topics = Topics.OFFRE_VALIDEE, groupId = GROUPE)
    public void offreValidee(String json) {
        vueService.surOffreValidee(jsonMapper.readValue(json, OffreValideeEvent.class));
    }

    @KafkaListener(topics = Topics.CANDIDATURE_CONFIRMEE, groupId = GROUPE)
    public void confirmee(String json) {
        vueService.surConfirmee(jsonMapper.readValue(json, CandidatureConfirmeeEvent.class));
    }

    @KafkaListener(topics = Topics.CANDIDATURE_ANNULEE, groupId = GROUPE)
    public void annulee(String json) {
        vueService.surAnnulee(jsonMapper.readValue(json, CandidatureAnnuleeEvent.class));
    }

    @KafkaListener(topics = Topics.CANDIDATURE_STATUT_MODIFIE, groupId = GROUPE)
    public void statutModifie(String json) {
        vueService.surStatutModifie(jsonMapper.readValue(json, StatutModifieEvent.class));
    }

    @KafkaListener(topics = Topics.ANALYSE_TERMINEE, groupId = GROUPE)
    public void analyseTerminee(String json) {
        vueService.surAnalyseTerminee(jsonMapper.readValue(json, AnalyseTermineeEvent.class));
    }
}
