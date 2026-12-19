package com.emsi.offreservice.service;

import com.emsi.offreservice.dto.ExigenceDto;
import com.emsi.offreservice.dto.OffreDetailResponse;
import com.emsi.offreservice.dto.OffreRequest;
import com.emsi.offreservice.dto.OffreResponse;
import com.emsi.offreservice.dto.OffreUpdateRequest;
import com.emsi.offreservice.entity.ExigenceOffre;
import com.emsi.offreservice.entity.Offre;
import com.emsi.offreservice.enums.StatutOffre;
import com.emsi.offreservice.enums.TypeContrat;
import com.emsi.offreservice.exception.ConflictException;
import com.emsi.offreservice.exception.RequeteInvalideException;
import com.emsi.offreservice.exception.ResourceNotFoundException;
import com.emsi.offreservice.feignclient.RecruteurDto;
import com.emsi.offreservice.feignclient.RecruteurRequest;
import com.emsi.contratevent.commun.Topics;
import com.emsi.contratevent.offre.OffreArchiveeEvent;
import com.emsi.offreservice.outbox.OutboxService;
import com.emsi.offreservice.repository.OffreRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class OffreService {

    private final OffreRepository repository;
    private final RecruteurRequest recruteurRequest;
    private final OutboxService outbox;

    public OffreService(OffreRepository repository, RecruteurRequest recruteurRequest, OutboxService outbox) {
        this.outbox = outbox;
        this.repository = repository;
        this.recruteurRequest = recruteurRequest;
    }

    @Transactional
    public OffreResponse creer(OffreRequest request) {
        verifierDates(null, request.dateLimite());
        // Le recruteur doit exister et être actif dans recruteur-service (appel OpenFeign)
        RecruteurDto recruteur = recruteurRequest.getRecruteurById(request.recruteurId());
        if (!recruteur.actif()) {
            throw new RequeteInvalideException("Ce recruteur est désactivé : il ne peut pas créer d'offre");
        }
        Offre offre = new Offre(recruteur.id());
        remplir(offre, request.titre(), request.entreprise(), request.ville(), request.typeContrat(),
                request.domaine(), request.duree(), request.niveauEtude(), request.description(),
                request.dateLimite(), request.exigences());
        return OffreResponse.from(repository.save(offre));
    }

    /**
     * Recherche multicritère ; tous les filtres sont facultatifs.
     *
     * @param ouvertes true = offres publiées dont la date limite n'est pas dépassée
     * @param q        texte recherché dans le titre ou l'entreprise
     */
    public List<OffreResponse> lister(StatutOffre statut, UUID recruteurId, String ville, TypeContrat typeContrat,
                                      String domaine, Boolean ouvertes, String q) {
        Specification<Offre> filtres = (root, query, cb) -> {
            List<Predicate> predicats = new ArrayList<>();
            if (statut != null) {
                predicats.add(cb.equal(root.get("statut"), statut));
            }
            if (recruteurId != null) {
                predicats.add(cb.equal(root.get("recruteurId"), recruteurId));
            }
            if (ville != null && !ville.isBlank()) {
                predicats.add(cb.equal(cb.lower(root.get("ville")), ville.trim().toLowerCase(Locale.ROOT)));
            }
            if (typeContrat != null) {
                predicats.add(cb.equal(root.get("typeContrat"), typeContrat));
            }
            if (domaine != null && !domaine.isBlank()) {
                predicats.add(cb.equal(cb.lower(root.get("domaine")), domaine.trim().toLowerCase(Locale.ROOT)));
            }
            if (Boolean.TRUE.equals(ouvertes)) {
                predicats.add(cb.equal(root.get("statut"), StatutOffre.PUBLIEE));
                predicats.add(cb.or(cb.isNull(root.get("dateLimite")),
                        cb.greaterThanOrEqualTo(root.<LocalDate>get("dateLimite"), LocalDate.now())));
            }
            if (q != null && !q.isBlank()) {
                String motif = "%" + q.trim().toLowerCase(Locale.ROOT) + "%";
                predicats.add(cb.or(cb.like(cb.lower(root.get("titre")), motif),
                        cb.like(cb.lower(root.get("entreprise")), motif)));
            }
            return cb.and(predicats.toArray(new Predicate[0]));
        };
        return repository.findAll(filtres, Sort.by(Sort.Direction.DESC, "datePublication"))
                .stream().map(OffreResponse::from).toList();
    }

    public OffreResponse trouver(UUID id) {
        return OffreResponse.from(chercher(id));
    }

    /** Offre enrichie avec le recruteur responsable (appel OpenFeign). */
    public OffreDetailResponse trouverDetail(UUID id) {
        Offre offre = chercher(id);
        RecruteurDto recruteur = recruteurRequest.getRecruteurById(offre.getRecruteurId());
        return new OffreDetailResponse(OffreResponse.from(offre),
                recruteur.nom(), recruteur.prenom(), recruteur.email());
    }

    @Transactional
    public OffreResponse modifier(UUID id, OffreUpdateRequest request) {
        Offre offre = chercher(id);
        if (offre.getStatut() == StatutOffre.ARCHIVEE) {
            throw new ConflictException("Une offre archivée ne peut plus être modifiée");
        }
        verifierDates(offre.getDatePublication(), request.dateLimite());
        remplir(offre, request.titre(), request.entreprise(), request.ville(), request.typeContrat(),
                request.domaine(), request.duree(), request.niveauEtude(), request.description(),
                request.dateLimite(), request.exigences());
        return OffreResponse.from(offre);
    }

    /** BROUILLON → PUBLIEE : fixe la date de publication à aujourd'hui si elle n'existe pas encore. */
    @Transactional
    public OffreResponse publier(UUID id) {
        Offre offre = chercher(id);
        if (offre.getStatut() == StatutOffre.ARCHIVEE) {
            throw new ConflictException("Une offre archivée ne peut pas être republiée");
        }
        if (offre.getDateLimite() != null && offre.getDateLimite().isBefore(LocalDate.now())) {
            throw new ConflictException("La date limite est déjà dépassée : modifiez-la avant de publier");
        }
        if (offre.getDatePublication() == null) {
            offre.setDatePublication(LocalDate.now());
        }
        offre.setStatut(StatutOffre.PUBLIEE);
        return OffreResponse.from(offre);
    }

    @Transactional
    public OffreResponse archiver(UUID id) {
        Offre offre = chercher(id);
        if (offre.getStatut() != StatutOffre.ARCHIVEE) {
            offre.setStatut(StatutOffre.ARCHIVEE);
            // Fait publié via l'outbox : candidat-service annule les candidatures encore ouvertes (compensation)
            outbox.ecrire(Topics.OFFRE_ARCHIVEE, offre.getId().toString(), OffreArchiveeEvent.creer(
                    "offre-" + offre.getId(), null, offre.getId(), offre.getTitre(), offre.getEntreprise(),
                    offre.getRecruteurId()));
        }
        return OffreResponse.from(offre);
    }

    @Transactional
    public void supprimer(UUID id) {
        repository.delete(chercher(id));
    }

    private Offre chercher(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Offre introuvable : " + id));
    }

    private void verifierDates(LocalDate datePublication, LocalDate dateLimite) {
        if (datePublication != null && dateLimite != null && dateLimite.isBefore(datePublication)) {
            throw new RequeteInvalideException("La date limite doit être postérieure à la date de publication");
        }
    }

    private void remplir(Offre offre, String titre, String entreprise, String ville, TypeContrat typeContrat,
                         String domaine, String duree, String niveauEtude, String description,
                         LocalDate dateLimite, List<ExigenceDto> exigences) {
        offre.setTitre(titre.trim());
        offre.setEntreprise(entreprise.trim());
        offre.setVille(ville.trim());
        offre.setTypeContrat(typeContrat);
        offre.setDomaine(domaine.trim());
        offre.setDuree(duree);
        offre.setNiveauEtude(niveauEtude);
        offre.setDescription(description);
        offre.setDateLimite(dateLimite);
        List<ExigenceOffre> lignes = new ArrayList<>();
        if (exigences != null) {
            int ordre = 0;
            for (ExigenceDto e : exigences) {
                lignes.add(new ExigenceOffre(e.type(), e.libelle().trim(), ordre++));
            }
        }
        offre.remplacerExigences(lignes);
    }
}
