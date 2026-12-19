package com.emsi.offreservice.saga;

import com.emsi.contratevent.candidat.CandidatureCreeeEvent;
import com.emsi.contratevent.commun.CandidaturePayload;
import com.emsi.contratevent.commun.Topics;
import com.emsi.contratevent.offre.OffreRefuseeEvent;
import com.emsi.contratevent.offre.OffreValideeEvent;
import com.emsi.offreservice.entity.Offre;
import com.emsi.offreservice.enums.StatutOffre;
import com.emsi.offreservice.inbox.InboxService;
import com.emsi.offreservice.outbox.OutboxService;
import com.emsi.offreservice.repository.OffreRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Optional;

/**
 * Participation d'offre-service à la saga « candidature » : valider que l'offre existe, est publiée et non expirée.
 * Remplace l'ancien appel synchrone candidat-service → offre-service (OpenFeign) du chemin de création.
 * offre-service est propriétaire des données de l'offre : il les publie dans l'événement (payload enrichi).
 */
@Service
public class OffreSagaService {

    private static final Logger log = LoggerFactory.getLogger(OffreSagaService.class);

    private final OffreRepository repository;
    private final InboxService inbox;
    private final OutboxService outbox;

    public OffreSagaService(OffreRepository repository, InboxService inbox, OutboxService outbox) {
        this.repository = repository;
        this.inbox = inbox;
        this.outbox = outbox;
    }

    @Transactional
    public void surCandidatureCreee(CandidatureCreeeEvent e) {
        if (!inbox.marquerTraite(e.eventId())) {
            log.info("candidature.creee {} déjà traité : ignoré", e.eventId());
            return;
        }
        CandidaturePayload candidature = e.candidature();
        String cle = candidature.id().toString();

        Optional<Offre> trouvee = repository.findById(candidature.offreId());
        if (trouvee.isEmpty()) {
            refuser(e, cle, "offre introuvable");
            return;
        }
        Offre offre = trouvee.get();
        if (offre.getStatut() != StatutOffre.PUBLIEE) {
            refuser(e, cle, "l'offre n'est pas ouverte aux candidatures (statut " + offre.getStatut() + ")");
            return;
        }
        if (offre.getDateLimite() != null && offre.getDateLimite().isBefore(LocalDate.now())) {
            refuser(e, cle, "la date limite de candidature est dépassée");
            return;
        }
        CandidaturePayload enrichie = candidature.avecOffre(offre.getTitre(), offre.getEntreprise(), offre.getVille(),
                offre.getTypeContrat() != null ? offre.getTypeContrat().name() : null,
                offre.getDateLimite() != null ? offre.getDateLimite().toString() : null,
                offre.getRecruteurId());
        outbox.ecrire(Topics.OFFRE_VALIDEE, cle,
                OffreValideeEvent.creer(e.correlationId(), e.eventId(), enrichie));
    }

    private void refuser(CandidatureCreeeEvent e, String cle, String motif) {
        outbox.ecrire(Topics.OFFRE_REFUSEE, cle,
                OffreRefuseeEvent.creer(e.correlationId(), e.eventId(), e.candidature(), motif));
    }
}
