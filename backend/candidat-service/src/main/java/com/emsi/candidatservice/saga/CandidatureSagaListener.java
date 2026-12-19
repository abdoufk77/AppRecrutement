package com.emsi.candidatservice.saga;

import com.emsi.contratevent.commun.Topics;
import com.emsi.contratevent.ia.AnalyseDemarreeEvent;
import com.emsi.contratevent.ia.AnalyseEchoueeEvent;
import com.emsi.contratevent.ia.AnalyseTermineeEvent;
import com.emsi.contratevent.offre.OffreArchiveeEvent;
import com.emsi.contratevent.offre.OffreRefuseeEvent;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/**
 * Écouteurs de la saga (groupe « candidat-service »). Rôle : désérialiser puis déléguer au service transactionnel.
 * Une exception ici déclenche les reprises du KafkaConsumerConfig (3 tentatives) puis un log ERROR.
 */
@Component
public class CandidatureSagaListener {

    private static final String GROUPE = "candidat-service";

    private final CandidatureSagaService saga;
    private final JsonMapper jsonMapper;

    public CandidatureSagaListener(CandidatureSagaService saga, JsonMapper jsonMapper) {
        this.saga = saga;
        this.jsonMapper = jsonMapper;
    }

    @KafkaListener(topics = Topics.OFFRE_REFUSEE, groupId = GROUPE)
    public void offreRefusee(String json) {
        saga.surOffreRefusee(jsonMapper.readValue(json, OffreRefuseeEvent.class));
    }

    @KafkaListener(topics = Topics.ANALYSE_DEMARREE, groupId = GROUPE)
    public void analyseDemarree(String json) {
        saga.surAnalyseDemarree(jsonMapper.readValue(json, AnalyseDemarreeEvent.class));
    }

    @KafkaListener(topics = Topics.ANALYSE_ECHOUEE, groupId = GROUPE)
    public void analyseEchouee(String json) {
        saga.surAnalyseEchouee(jsonMapper.readValue(json, AnalyseEchoueeEvent.class));
    }

    @KafkaListener(topics = Topics.ANALYSE_TERMINEE, groupId = GROUPE)
    public void analyseTerminee(String json) {
        saga.surAnalyseTerminee(jsonMapper.readValue(json, AnalyseTermineeEvent.class));
    }

    @KafkaListener(topics = Topics.OFFRE_ARCHIVEE, groupId = GROUPE)
    public void offreArchivee(String json) {
        saga.surOffreArchivee(jsonMapper.readValue(json, OffreArchiveeEvent.class));
    }
}
