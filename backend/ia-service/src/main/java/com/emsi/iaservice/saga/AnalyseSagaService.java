package com.emsi.iaservice.saga;

import com.emsi.contratevent.candidat.CandidatureAnnuleeEvent;
import com.emsi.contratevent.commun.CandidaturePayload;
import com.emsi.contratevent.commun.Topics;
import com.emsi.contratevent.ia.AnalyseDemarreeEvent;
import com.emsi.contratevent.ia.AnalyseEchoueeEvent;
import com.emsi.contratevent.offre.OffreValideeEvent;
import com.emsi.iaservice.entity.AnalyseCv;
import com.emsi.iaservice.enums.StatutAnalyse;
import com.emsi.iaservice.inbox.InboxService;
import com.emsi.iaservice.outbox.OutboxService;
import com.emsi.iaservice.repository.AnalyseCvRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

import java.util.EnumSet;
import java.util.Set;

/**
 * Participation d'ia-service à la saga « candidature » : il détient la capacité d'analyse (équivalent du stock).
 * Réservation : offre.validee → analyse prise en charge (candidature.analyse.demarree) ou refusée (…echouee).
 * Compensation : candidature.annulee → analyse abandonnée (ANNULEE), l'équivalent de la libération du stock.
 */
@Service
public class AnalyseSagaService {

    private static final Logger log = LoggerFactory.getLogger(AnalyseSagaService.class);
    private static final Set<StatutAnalyse> OUVERTES = EnumSet.of(StatutAnalyse.EN_ATTENTE, StatutAnalyse.EN_COURS);
    private static final Set<StatutAnalyse> EXISTANTES = EnumSet.of(
            StatutAnalyse.EN_ATTENTE, StatutAnalyse.EN_COURS, StatutAnalyse.TERMINEE);

    private final AnalyseCvRepository repository;
    private final InboxService inbox;
    private final OutboxService outbox;
    private final JsonMapper jsonMapper;

    public AnalyseSagaService(AnalyseCvRepository repository, InboxService inbox, OutboxService outbox,
                              JsonMapper jsonMapper) {
        this.repository = repository;
        this.inbox = inbox;
        this.outbox = outbox;
        this.jsonMapper = jsonMapper;
    }

    @Transactional
    public void surOffreValidee(OffreValideeEvent e) {
        if (!inbox.marquerTraite(e.eventId())) {
            log.info("candidature.offre.validee {} déjà traité : ignoré", e.eventId());
            return;
        }
        CandidaturePayload candidature = e.candidature();
        String cle = candidature.id().toString();

        if (candidature.cvId() == null) {
            outbox.ecrire(Topics.ANALYSE_ECHOUEE, cle, AnalyseEchoueeEvent.creer(
                    e.correlationId(), e.eventId(), candidature, null, "aucun CV n'est joint à la candidature"));
            return;
        }
        if (repository.existsByCandidatureIdAndStatutIn(candidature.id(), EXISTANTES)) {
            // Filet de sécurité en plus de l'inbox : une candidature n'a qu'une analyse active
            log.info("Une analyse existe déjà pour la candidature {} : réservation ignorée", candidature.id());
            return;
        }
        AnalyseCv analyse = new AnalyseCv(candidature.id(), candidature.cvId(), e.correlationId(),
                jsonMapper.writeValueAsString(candidature));
        analyse.setStatut(StatutAnalyse.EN_COURS);
        analyse = repository.save(analyse);
        outbox.ecrire(Topics.ANALYSE_DEMARREE, cle, AnalyseDemarreeEvent.creer(
                e.correlationId(), e.eventId(), candidature, analyse.getId()));
    }

    /** Compensation idempotente : rejouée, elle ne trouve plus d'analyse ouverte et ne fait rien. */
    @Transactional
    public void surCandidatureAnnulee(CandidatureAnnuleeEvent e) {
        if (!inbox.marquerTraite(e.eventId())) {
            return;
        }
        int liberees = repository.changerStatutSi(e.candidature().id(), StatutAnalyse.ANNULEE, OUVERTES);
        if (liberees == 0) {
            log.info("candidature.annulee : aucune analyse ouverte à abandonner pour la candidature {}", e.candidature().id());
        } else {
            log.info("candidature.annulee : analyse de la candidature {} abandonnée", e.candidature().id());
        }
    }
}
