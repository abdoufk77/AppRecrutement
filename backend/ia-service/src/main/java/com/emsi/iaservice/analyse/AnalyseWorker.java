package com.emsi.iaservice.analyse;

import com.emsi.iaservice.dto.EchecAnalyseRequest;
import com.emsi.iaservice.dto.ResultatAnalyseRequest;
import com.emsi.iaservice.entity.AnalyseCv;
import com.emsi.iaservice.enums.StatutAnalyse;
import com.emsi.iaservice.feignclient.ContenuFichierRequest;
import com.emsi.iaservice.feignclient.OffreDto;
import com.emsi.iaservice.feignclient.OffreRequest;
import com.emsi.iaservice.repository.AnalyseCvRepository;
import com.emsi.iaservice.service.AnalyseCvService;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.ratelimiter.RequestNotPermitted;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Moteur d'analyse automatique : toutes les 10 s, prend les analyses EN_COURS (créées par la saga de candidature),
 * lit le CV et l'offre, interroge Gemini puis enregistre le résultat (ce qui publie analyse.terminee pour la saga).
 * Après 3 échecs réels, l'analyse passe en ECHEC (le recruteur peut consulter le PDF manuellement).
 */
@Component
public class AnalyseWorker {

    private static final Logger log = LoggerFactory.getLogger(AnalyseWorker.class);
    private static final int TENTATIVES_MAX = 3;
    private static final int PAR_PASSAGE = 2;

    private final AnalyseCvRepository repository;
    private final AnalyseCvService service;
    private final AnalyseurCv analyseur;
    private final ContenuFichierRequest fichiers;
    private final OffreRequest offres;
    private final JsonMapper jsonMapper;
    private final Map<UUID, Integer> echecs = new ConcurrentHashMap<>();

    public AnalyseWorker(AnalyseCvRepository repository, AnalyseCvService service, AnalyseurCv analyseur,
                         ContenuFichierRequest fichiers, OffreRequest offres, JsonMapper jsonMapper) {
        this.repository = repository;
        this.service = service;
        this.analyseur = analyseur;
        this.fichiers = fichiers;
        this.offres = offres;
        this.jsonMapper = jsonMapper;
    }

    @Scheduled(fixedDelay = 10_000, initialDelay = 20_000)
    public void traiter() {
        if (!analyseur.disponible()) {
            return;
        }
        List<AnalyseCv> ouvertes = repository.findByStatut(StatutAnalyse.EN_COURS);
        int faites = 0;
        for (AnalyseCv a : ouvertes) {
            if (faites >= PAR_PASSAGE) {
                break;
            }
            faites++;
            try {
                analyser(a);
                echecs.remove(a.getId());
            } catch (RequestNotPermitted | CallNotPermittedException e) {
                log.info("Analyse {} reportée : quota ou circuit du moteur IA ({})", a.getId(), e.getClass().getSimpleName());
                return;
            } catch (Exception e) {
                int n = echecs.merge(a.getId(), 1, Integer::sum);
                log.warn("Analyse {} : tentative {}/{} échouée : {} {}", a.getId(), n, TENTATIVES_MAX,
                        e.getClass().getSimpleName(), e.getMessage());
                if (n >= TENTATIVES_MAX) {
                    echecs.remove(a.getId());
                    try {
                        service.marquerEchec(a.getId(), new EchecAnalyseRequest("Le moteur d'analyse n'a pas pu traiter ce CV."));
                    } catch (Exception ignore) {
                        log.warn("Impossible de marquer l'analyse {} en échec : {}", a.getId(), ignore.getMessage());
                    }
                }
            }
        }
    }

    private void analyser(AnalyseCv a) {
        byte[] pdf = fichiers.telecharger(a.getCvId());
        OffreDto offre = null;
        String titre = null;
        if (a.getCandidatureJson() != null) {
            JsonNode c = jsonMapper.readTree(a.getCandidatureJson());
            titre = c.path("offreTitre").asText(null);
            String offreId = c.path("offreId").asText(null);
            if (offreId != null) {
                try {
                    offre = offres.getOffreById(UUID.fromString(offreId));
                } catch (Exception e) {
                    log.info("Détails de l'offre {} indisponibles : analyse avec le titre seul", offreId);
                }
            }
        }
        ResultatAnalyseRequest resultat = analyseur.analyser(pdf, "application/pdf", offre, titre);
        service.enregistrerResultat(a.getId(), resultat);
        log.info("Analyse {} terminée : score {}", a.getId(), resultat.score());
    }
}
