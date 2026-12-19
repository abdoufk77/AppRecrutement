package com.emsi.iaservice.service;

import com.emsi.iaservice.dto.AnalyseRequest;
import com.emsi.iaservice.dto.AnalyseResponse;
import com.emsi.iaservice.dto.EchecAnalyseRequest;
import com.emsi.iaservice.dto.ResultatAnalyseRequest;
import com.emsi.iaservice.entity.AnalyseCv;
import com.emsi.iaservice.enums.StatutAnalyse;
import com.emsi.iaservice.exception.ConflictException;
import com.emsi.iaservice.exception.RequeteInvalideException;
import com.emsi.iaservice.exception.ResourceNotFoundException;
import com.emsi.iaservice.feignclient.CandidatureDto;
import com.emsi.iaservice.feignclient.CandidatureRequest;
import com.emsi.contratevent.commun.CandidaturePayload;
import com.emsi.contratevent.commun.Topics;
import com.emsi.contratevent.ia.AnalyseEchoueeEvent;
import com.emsi.contratevent.ia.AnalyseTermineeEvent;
import com.emsi.iaservice.outbox.OutboxService;
import com.emsi.iaservice.repository.AnalyseCvRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tools.jackson.databind.json.JsonMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Cycle de vie d'une analyse : EN_ATTENTE → EN_COURS → TERMINEE, ou ECHEC depuis EN_ATTENTE / EN_COURS.
 */
@Service
@Transactional(readOnly = true)
public class AnalyseCvService {

    private static final Logger log = LoggerFactory.getLogger(AnalyseCvService.class);

    private final AnalyseCvRepository repository;
    private final CandidatureRequest candidatureRequest;
    private final OutboxService outbox;
    private final JsonMapper jsonMapper;

    public AnalyseCvService(AnalyseCvRepository repository, CandidatureRequest candidatureRequest,
                            OutboxService outbox, JsonMapper jsonMapper) {
        this.repository = repository;
        this.candidatureRequest = candidatureRequest;
        this.outbox = outbox;
        this.jsonMapper = jsonMapper;
    }

    @Transactional
    public AnalyseResponse demander(AnalyseRequest request) {
        if (repository.existsByCandidatureIdAndCvIdAndStatutNot(
                request.candidatureId(), request.cvId(), StatutAnalyse.ECHEC)) {
            throw new ConflictException("Une analyse existe déjà pour cette candidature et ce CV");
        }
        // La candidature doit exister dans candidat-service et porter ce CV (appel OpenFeign)
        CandidatureDto candidature = candidatureRequest.getCandidatureById(request.candidatureId());
        if (candidature.cvId() != null && !candidature.cvId().equals(request.cvId())) {
            throw new RequeteInvalideException("Ce CV n'est pas celui joint à la candidature");
        }
        if ("ACCEPTEE".equals(candidature.statut()) || "REFUSEE".equals(candidature.statut())) {
            throw new RequeteInvalideException("La candidature est déjà clôturée");
        }
        AnalyseCv analyse = repository.save(new AnalyseCv(request.candidatureId(), request.cvId()));
        return AnalyseResponse.from(analyse);
    }

    public List<AnalyseResponse> lister(UUID candidatureId, StatutAnalyse statut) {
        List<AnalyseCv> analyses;
        if (candidatureId != null && statut != null) {
            analyses = repository.findByCandidatureIdAndStatut(candidatureId, statut);
        } else if (candidatureId != null) {
            analyses = repository.findByCandidatureId(candidatureId);
        } else if (statut != null) {
            analyses = repository.findByStatut(statut);
        } else {
            analyses = repository.findAll();
        }
        return analyses.stream().map(AnalyseResponse::from).toList();
    }

    public AnalyseResponse trouver(UUID id) {
        return AnalyseResponse.from(chercher(id));
    }

    @Transactional
    public AnalyseResponse demarrer(UUID id) {
        AnalyseCv analyse = chercher(id);
        exigerStatut(analyse, "démarrée", StatutAnalyse.EN_ATTENTE);
        analyse.setStatut(StatutAnalyse.EN_COURS);
        return AnalyseResponse.from(analyse);
    }

    @Transactional
    public AnalyseResponse enregistrerResultat(UUID id, ResultatAnalyseRequest resultat) {
        AnalyseCv analyse = chercher(id);
        exigerStatut(analyse, "terminée", StatutAnalyse.EN_ATTENTE, StatutAnalyse.EN_COURS);
        analyse.setCompetences(resultat.competences().stream()
                .map(String::trim)
                .filter(c -> !c.isEmpty())
                .distinct()
                .toList());
        analyse.setScore(resultat.score());
        analyse.setJustification(resultat.justification());
        analyse.setStatut(StatutAnalyse.TERMINEE);
        // Saga : le résultat est un fait publié par ia-service (propriétaire de l'analyse)
        CandidaturePayload candidature = candidatureDeLaSaga(analyse);
        if (candidature != null) {
            outbox.ecrire(Topics.ANALYSE_TERMINEE, candidature.id().toString(), AnalyseTermineeEvent.creer(
                    analyse.getCorrelationId(), null, candidature, analyse.getId(), analyse.getScore(),
                    List.copyOf(analyse.getCompetences()), analyse.getJustification()));
        }
        return AnalyseResponse.from(analyse);
    }

    @Transactional
    public AnalyseResponse marquerEchec(UUID id, EchecAnalyseRequest request) {
        AnalyseCv analyse = chercher(id);
        exigerStatut(analyse, "marquée en échec", StatutAnalyse.EN_ATTENTE, StatutAnalyse.EN_COURS);
        if (request != null && request.motif() != null && !request.motif().isBlank()) {
            analyse.setJustification(request.motif().trim());
        }
        analyse.setStatut(StatutAnalyse.ECHEC);
        CandidaturePayload candidature = candidatureDeLaSaga(analyse);
        if (candidature != null) {
            outbox.ecrire(Topics.ANALYSE_ECHOUEE, candidature.id().toString(), AnalyseEchoueeEvent.creer(
                    analyse.getCorrelationId(), null, candidature, analyse.getId(), analyse.getJustification()));
        }
        return AnalyseResponse.from(analyse);
    }

    @Transactional
    public void supprimer(UUID id) {
        repository.delete(chercher(id));
    }

    /** Candidature de la saga conservée à la réservation ; null pour une analyse créée à la main (aucun événement). */
    private CandidaturePayload candidatureDeLaSaga(AnalyseCv analyse) {
        if (analyse.getCandidatureJson() == null) {
            log.info("Analyse {} créée hors saga : aucun événement publié", analyse.getId());
            return null;
        }
        return jsonMapper.readValue(analyse.getCandidatureJson(), CandidaturePayload.class);
    }

    private AnalyseCv chercher(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Analyse introuvable : " + id));
    }

    private void exigerStatut(AnalyseCv analyse, String action, StatutAnalyse... autorises) {
        for (StatutAnalyse s : autorises) {
            if (analyse.getStatut() == s) {
                return;
            }
        }
        throw new ConflictException("L'analyse ne peut pas être " + action
                + " : statut actuel " + analyse.getStatut());
    }
}
