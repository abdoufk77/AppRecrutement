package com.emsi.offreservice.saga;

import com.emsi.contratevent.candidat.CandidatureCreeeEvent;
import com.emsi.contratevent.commun.Topics;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
public class OffreSagaListener {

    private final OffreSagaService saga;
    private final JsonMapper jsonMapper;

    public OffreSagaListener(OffreSagaService saga, JsonMapper jsonMapper) {
        this.saga = saga;
        this.jsonMapper = jsonMapper;
    }

    @KafkaListener(topics = Topics.CANDIDATURE_CREEE, groupId = "offre-service")
    public void candidatureCreee(String json) {
        saga.surCandidatureCreee(jsonMapper.readValue(json, CandidatureCreeeEvent.class));
    }
}
