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
import com.emsi.offreservice.exception.ServiceExterneIndisponibleException;
import com.emsi.offreservice.feignclient.RecruteurDto;
import com.emsi.offreservice.feignclient.ResilientRecruteurs;
import com.emsi.offreservice.security.Acces;
import feign.FeignException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import io.github.resilience4j.ratelimiter.RequestNotPermitted;
import io.github.resilience4j.ratelimiter.annotation.RateLimiter;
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
    private final ResilientRecruteurs recruteurs;
    private final OutboxService outbox;

    public OffreService(OffreRepository repository, ResilientRecruteurs recruteurs, OutboxService outbox) {
        this.outbox = outbox;
        this.repository = repository;
        this.recruteurs = recruteurs;
    }

    @Transactional
    public OffreResponse creer(OffreRequest request) {
        Acces acces = Acces.courant();
        if (!acces.toutPermis() && !request.recruteurId().equals(profilRecruteur(acces))) {
            throw Acces.interdit("Vous ne pouvez créer une offre que pour votre propre compte recruteur");
        }
        verifierDates(null, request.dateLimite());
        // Le recruteur doit exister et être actif dans recruteur-service (appel OpenFeign)
        RecruteurDto recruteur = recruteurs.getRecruteurByIdStrict(request.recruteurId());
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
    public Page<OffreResponse> lister(StatutOffre statutDemande, UUID recruteurId, String ville, TypeContrat typeContrat,
                                      String domaine, Boolean ouvertes, String q, Pageable pageable) {
        // Visibilité : visiteurs et candidats ne voient que les offres publiées ; un recruteur y ajoute les siennes.
        Acces acces = Acces.courant();
        final boolean restreint = !acces.toutPermis();
        final UUID miennes = restreint && acces.recruteur() ? profilRecruteurOuNull(acces) : null;
        final StatutOffre statutFinal = statutDemande;
        Specification<Offre> filtres = (root, query, cb) -> {
            List<Predicate> predicats = new ArrayList<>();
            if (restreint) {
                Predicate publiee = cb.equal(root.get("statut"), StatutOffre.PUBLIEE);
                predicats.add(miennes == null ? publiee : cb.or(publiee, cb.equal(root.get("recruteurId"), miennes)));
            }
            if (statutFinal != null) {
                predicats.add(cb.equal(root.get("statut"), statutFinal));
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
        return repository.findAll(filtres, pageable).map(OffreResponse::from);
    }

    public OffreResponse trouver(UUID id) {
        return OffreResponse.from(chercherVisible(id));
    }

    /** Offre enrichie avec le recruteur responsable (appel OpenFeign). */
    @RateLimiter(name = "consultation", fallbackMethod = "detailLimite")
    public OffreDetailResponse trouverDetail(UUID id) {
        Offre offre = chercherVisible(id);
        RecruteurDto recruteur = recruteurs.getRecruteurByIdTolerant(offre.getRecruteurId());
        return new OffreDetailResponse(OffreResponse.from(offre),
                recruteur.nom(), recruteur.prenom(), recruteur.email());
    }

    /** Quota atteint : l'offre seule, sans le recruteur, sans appel Feign (mode dégradé). */
    public OffreDetailResponse detailLimite(UUID id, RequestNotPermitted cause) {
        return new OffreDetailResponse(OffreResponse.from(chercherVisible(id)), null, null, null);
    }

    @Transactional
    public OffreResponse modifier(UUID id, OffreUpdateRequest request) {
        Offre offre = chercherPourEcriture(id);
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
        Offre offre = chercherPourEcriture(id);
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
        Offre offre = chercherPourEcriture(id);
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
        repository.delete(chercherPourEcriture(id));
    }

    /** Lecture : une offre non publiée n'est visible que par son recruteur et les administrateurs (sinon : introuvable). */
    private Offre chercherVisible(UUID id) {
        Offre offre = chercher(id);
        if (offre.getStatut() != StatutOffre.PUBLIEE) {
            Acces acces = Acces.courant();
            if (!acces.toutPermis() && !(acces.recruteur() && offre.getRecruteurId().equals(profilRecruteur(acces)))) {
                throw new ResourceNotFoundException("Offre introuvable : " + id);
            }
        }
        return offre;
    }

    /** Écriture : seul le recruteur propriétaire (ou un administrateur) peut modifier, publier, archiver, supprimer. */
    private Offre chercherPourEcriture(UUID id) {
        Offre offre = chercher(id);
        Acces acces = Acces.courant();
        if (!acces.toutPermis() && !(acces.recruteur() && offre.getRecruteurId().equals(profilRecruteur(acces)))) {
            throw Acces.interdit("Cette offre appartient à un autre recruteur");
        }
        return offre;
    }

    /** Pour les listes : sans profil ou si recruteur-service est indisponible, on retombe sur les offres publiées. */
    private UUID profilRecruteurOuNull(Acces acces) {
        try {
            return profilRecruteur(acces);
        } catch (org.springframework.web.server.ResponseStatusException | ServiceExterneIndisponibleException e) {
            return null;
        }
    }

    /** Identifiant du profil recruteur du compte connecté (recruteur-service, avec cache et repli 503). */
    private UUID profilRecruteur(Acces acces) {
        if (!acces.recruteur() || acces.id() == null) {
            throw Acces.interdit("Réservé aux recruteurs");
        }
        try {
            return recruteurs.getRecruteurParKeycloakStrict(acces.id()).id();
        } catch (FeignException.NotFound e) {
            throw Acces.interdit("Aucun profil recruteur ne correspond à ce compte");
        }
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
