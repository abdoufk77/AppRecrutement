package com.emsi.notificationservice.saga;

import com.emsi.contratevent.candidat.CandidatureAnnuleeEvent;
import com.emsi.contratevent.candidat.CandidatureConfirmeeEvent;
import com.emsi.contratevent.candidat.StatutModifieEvent;
import com.emsi.contratevent.commun.Topics;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
public class NotificationSagaListener {

    private static final String GROUPE = "notification-service";

    private final NotificationSagaService service;
    private final JsonMapper jsonMapper;

    public NotificationSagaListener(NotificationSagaService service, JsonMapper jsonMapper) {
        this.service = service;
        this.jsonMapper = jsonMapper;
    }

    @KafkaListener(topics = Topics.CANDIDATURE_CONFIRMEE, groupId = GROUPE)
    public void confirmee(String json) {
        service.surCandidatureConfirmee(jsonMapper.readValue(json, CandidatureConfirmeeEvent.class));
    }

    @KafkaListener(topics = Topics.CANDIDATURE_ANNULEE, groupId = GROUPE)
    public void annulee(String json) {
        service.surCandidatureAnnulee(jsonMapper.readValue(json, CandidatureAnnuleeEvent.class));
    }

    @KafkaListener(topics = Topics.CANDIDATURE_STATUT_MODIFIE, groupId = GROUPE)
    public void statutModifie(String json) {
        service.surStatutModifie(jsonMapper.readValue(json, StatutModifieEvent.class));
    }
}
