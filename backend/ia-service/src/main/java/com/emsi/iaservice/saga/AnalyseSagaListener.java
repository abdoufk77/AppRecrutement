package com.emsi.iaservice.saga;

import com.emsi.contratevent.candidat.CandidatureAnnuleeEvent;
import com.emsi.contratevent.commun.Topics;
import com.emsi.contratevent.offre.OffreValideeEvent;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
public class AnalyseSagaListener {

    private static final String GROUPE = "ia-service";

    private final AnalyseSagaService saga;
    private final JsonMapper jsonMapper;

    public AnalyseSagaListener(AnalyseSagaService saga, JsonMapper jsonMapper) {
        this.saga = saga;
        this.jsonMapper = jsonMapper;
    }

    @KafkaListener(topics = Topics.OFFRE_VALIDEE, groupId = GROUPE)
    public void offreValidee(String json) {
        saga.surOffreValidee(jsonMapper.readValue(json, OffreValideeEvent.class));
    }

    @KafkaListener(topics = Topics.CANDIDATURE_ANNULEE, groupId = GROUPE)
    public void candidatureAnnulee(String json) {
        saga.surCandidatureAnnulee(jsonMapper.readValue(json, CandidatureAnnuleeEvent.class));
    }
}
