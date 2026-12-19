package com.emsi.candidatservice.saga;

import com.emsi.candidatservice.entity.Candidat;
import com.emsi.candidatservice.entity.Candidature;
import com.emsi.candidatservice.enums.StatutCandidature;
import com.emsi.candidatservice.inbox.InboxService;
import com.emsi.candidatservice.outbox.OutboxService;
import com.emsi.candidatservice.repository.CandidatureRepository;
import com.emsi.candidatservice.vue.CandidatureVue;
import com.emsi.candidatservice.vue.CandidatureVueRepository;
import com.emsi.contratevent.candidat.CandidatureAnnuleeEvent;
import com.emsi.contratevent.candidat.CandidatureConfirmeeEvent;
import com.emsi.contratevent.candidat.StatutModifieEvent;
import com.emsi.contratevent.commun.CandidaturePayload;
import com.emsi.contratevent.commun.Topics;
import com.emsi.contratevent.ia.AnalyseEchoueeEvent;
import com.emsi.contratevent.ia.AnalyseDemarreeEvent;
import com.emsi.contratevent.ia.AnalyseTermineeEvent;
import com.emsi.contratevent.offre.OffreArchiveeEvent;
import com.emsi.contratevent.offre.OffreRefuseeEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Participation de candidat-service à la saga chorégraphiée « candidature ».
 * Chaque méthode : (1) inbox, (2) transition par UPDATE conditionnel (0 ligne = on ignore, déjà traité ou trop tard),
 * (3) historique, (4) événement suivant écrit dans l'outbox. Tout dans UNE transaction.
 */
@Service
public class CandidatureSagaService {

    private static final Logger log = LoggerFactory.getLogger(CandidatureSagaService.class);

    private static final Set<StatutCandidature> EN_ATTENTE = EnumSet.of(StatutCandidature.EN_ATTENTE_OFFRE);
    private static final Set<StatutCandidature> ANALYSABLES = EnumSet.of(StatutCandidature.SOUMISE, StatutCandidature.EN_ANALYSE);
    /** Tout ce qui n'est pas final : annulable. */
    private static final Set<StatutCandidature> NON_FINAUX = EnumSet.complementOf(
            EnumSet.of(StatutCandidature.ACCEPTEE, StatutCandidature.REFUSEE, StatutCandidature.ANNULEE));

    private final CandidatureRepository repository;
    private final CandidatureVueRepository vueRepository;
    private final InboxService inbox;
    private final OutboxService outbox;

    public CandidatureSagaService(CandidatureRepository repository, CandidatureVueRepository vueRepository,
                                  InboxService inbox, OutboxService outbox) {
        this.repository = repository;
        this.vueRepository = vueRepository;
        this.inbox = inbox;
        this.outbox = outbox;
    }

    /** Échec 1 de la saga : l'offre est introuvable / fermée / expirée → annulation (aucune réservation n'a eu lieu). */
    @Transactional
    public void surOffreRefusee(OffreRefuseeEvent e) {
        if (!inbox.marquerTraite(e.eventId())) {
            return;
        }
        UUID id = e.candidature().id();
        if (repository.changerStatutSi(id, StatutCandidature.ANNULEE, EN_ATTENTE) == 0) {
            log.info("offre.refusee ignoré : la candidature {} n'est plus en attente de l'offre", id);
            return;
        }
        annuler(id, e.candidature(), e.eventId(), e.correlationId(), "Offre refusée : " + e.motif());
    }

    /** Étape finale heureuse : l'analyse est prise en charge → la candidature est confirmée (SOUMISE). */
    @Transactional
    public void surAnalyseDemarree(AnalyseDemarreeEvent e) {
        if (!inbox.marquerTraite(e.eventId())) {
            return;
        }
        UUID id = e.candidature().id();
        if (repository.changerStatutSi(id, StatutCandidature.SOUMISE, EN_ATTENTE) == 0) {
            log.info("candidature.analyse.demarree ignoré : la candidature {} n'est plus en attente", id);
            return;
        }
        Candidature c = repository.findById(id).orElseThrow();
        c.ajouterHistorique(StatutCandidature.SOUMISE, "Candidature confirmée : offre valide, analyse du CV démarrée.");
        outbox.ecrire(Topics.CANDIDATURE_CONFIRMEE, id.toString(), CandidatureConfirmeeEvent.creer(
                e.correlationId(), e.eventId(), e.candidature().avecStatut(StatutCandidature.SOUMISE.name())));
    }

    /** Échec 2 de la saga : l'analyse ne peut pas être prise en charge (ex. aucun CV) → annulation. */
    @Transactional
    public void surAnalyseEchouee(AnalyseEchoueeEvent e) {
        if (!inbox.marquerTraite(e.eventId())) {
            return;
        }
        UUID id = e.candidature().id();
        if (repository.changerStatutSi(id, StatutCandidature.ANNULEE, EN_ATTENTE) == 0) {
            log.warn("candidature.analyse.echouee reçu alors que la candidature {} est déjà confirmée : "
                    + "aucune annulation, l'évaluation reste manuelle", id);
            return;
        }
        annuler(id, e.candidature(), e.eventId(), e.correlationId(), "Analyse impossible : " + e.motif());
    }

    /** Résultat de l'analyse : la candidature passe en évaluation et le candidat est prévenu (s'il le souhaite). */
    @Transactional
    public void surAnalyseTerminee(AnalyseTermineeEvent e) {
        if (!inbox.marquerTraite(e.eventId())) {
            return;
        }
        UUID id = e.candidature().id();
        if (repository.changerStatutSi(id, StatutCandidature.EN_EVALUATION, ANALYSABLES) == 0) {
            log.info("candidature.analyse.terminee ignoré : la candidature {} a déjà évolué", id);
            return;
        }
        Candidature c = repository.findById(id).orElseThrow();
        String note = "Analyse du CV terminée (score " + Math.round(e.score()) + "/100).";
        c.ajouterHistorique(StatutCandidature.EN_EVALUATION, note);
        publierStatut(c, StatutCandidature.SOUMISE.name(), StatutCandidature.EN_EVALUATION.name(), note,
                e.correlationId(), e.eventId());
    }

    /** Compensation : l'offre est archivée → les candidatures encore ouvertes sont annulées une à une. */
    @Transactional
    public void surOffreArchivee(OffreArchiveeEvent e) {
        if (!inbox.marquerTraite(e.eventId())) {
            return;
        }
        List<Candidature> ouvertes = repository.findByOffreIdAndStatutIn(e.offreId(), NON_FINAUX);
        for (Candidature c : ouvertes) {
            UUID id = c.getId();
            if (repository.changerStatutSi(id, StatutCandidature.ANNULEE, NON_FINAUX) == 0) {
                continue;
            }
            CandidaturePayload payload = payloadDepuis(repository.findById(id).orElseThrow());
            annuler(id, payload, e.eventId(), c.getIdempotencyKey() != null ? c.getIdempotencyKey() : e.correlationId(),
                    "L'offre « " + e.titre() + " » a été archivée.");
        }
        log.info("offre.archivee : {} candidature(s) annulée(s) pour l'offre {}", ouvertes.size(), e.offreId());
    }

    // ------------------------------------------------------------------ utilitaires partagés avec CandidatureService

    /** Publie candidature.annulee (déclenche la compensation chez ia-service) et trace l'historique. */
    public void annuler(UUID id, CandidaturePayload payload, UUID causationId, String correlationId, String motif) {
        Candidature c = repository.findById(id).orElseThrow();
        c.ajouterHistorique(StatutCandidature.ANNULEE, motif);
        outbox.ecrire(Topics.CANDIDATURE_ANNULEE, id.toString(), CandidatureAnnuleeEvent.creer(
                correlationId, causationId, payload.avecStatut(StatutCandidature.ANNULEE.name()), motif));
    }

    public void publierStatut(Candidature c, String ancien, String nouveau, String note,
                              String correlationId, UUID causationId) {
        Candidat candidat = c.getCandidat();
        outbox.ecrire(Topics.CANDIDATURE_STATUT_MODIFIE, c.getId().toString(), StatutModifieEvent.creer(
                correlationId, causationId, payloadDepuis(c).avecStatut(nouveau), ancien, nouveau, note,
                candidat.isNotifStatuts()));
    }

    /** Payload « local » : données du candidat + candidature ; les champs de l'offre viennent de la vue (déjà projetés). */
    public CandidaturePayload payloadDepuis(Candidature c) {
        Candidat k = c.getCandidat();
        CandidaturePayload base = new CandidaturePayload(c.getId(), k.getId(), k.getKeycloakId(), k.getNom(),
                k.getPrenom(), k.getEmail(), c.getOffreId(), null, null, null, null, null, null,
                c.getCvId(), c.getMessage(), c.getDateCandidature().toString(), c.getStatut().name());
        return vueRepository.findById(c.getId())
                .map((CandidatureVue v) -> base.avecOffre(v.getOffreTitre(), v.getOffreEntreprise(), v.getOffreVille(),
                        v.getOffreTypeContrat(), v.getOffreDateLimite(), v.getRecruteurId()))
                .orElse(base);
    }
}
