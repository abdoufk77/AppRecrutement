package com.emsi.candidatservice.service;

import com.emsi.candidatservice.dto.CandidatRequest;
import com.emsi.candidatservice.dto.CandidatResponse;
import com.emsi.candidatservice.dto.CvRequest;
import com.emsi.candidatservice.dto.ExperienceDto;
import com.emsi.candidatservice.dto.FormationDto;
import com.emsi.candidatservice.dto.ProfilCandidatRequest;
import com.emsi.candidatservice.dto.ProjetDto;
import com.emsi.candidatservice.entity.Candidat;
import com.emsi.candidatservice.exception.ConflictException;
import com.emsi.candidatservice.exception.RequeteInvalideException;
import com.emsi.candidatservice.exception.ResourceNotFoundException;
import com.emsi.candidatservice.feignclient.FichierDto;
import com.emsi.candidatservice.feignclient.ResilientFichiers;
import com.emsi.candidatservice.repository.CandidatRepository;
import com.emsi.candidatservice.repository.CandidatureRepository;
import com.emsi.candidatservice.security.Identite;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class CandidatService {

    private final CandidatRepository repository;
    private final CandidatureRepository candidatureRepository;
    private final ResilientFichiers fichiers;

    public CandidatService(CandidatRepository repository, CandidatureRepository candidatureRepository,
                           ResilientFichiers fichiers) {
        this.repository = repository;
        this.candidatureRepository = candidatureRepository;
        this.fichiers = fichiers;
    }

    @Transactional
    public CandidatResponse creer(CandidatRequest request) {
        String email = normaliser(request.email());
        if (repository.existsByKeycloakId(request.keycloakId())) {
            throw new ConflictException("Un candidat existe déjà pour cet identifiant Keycloak");
        }
        if (repository.existsByEmail(email)) {
            throw new ConflictException("Cet email est déjà utilisé");
        }
        Candidat candidat = new Candidat(request.keycloakId().trim(), request.nom().trim(),
                request.prenom().trim(), email, request.telephone());
        return CandidatResponse.from(repository.save(candidat));
    }

    public org.springframework.data.domain.Page<CandidatResponse> lister(Boolean actif, org.springframework.data.domain.Pageable pageable) {
        return ((actif == null) ? repository.findAll(pageable) : repository.findByActif(actif, pageable))
                .map(CandidatResponse::from);
    }

    /** Profil du seul compte indiqué (liste vide s'il n'a pas encore de profil). */
    public List<CandidatResponse> listerSeulement(String keycloakId) {
        return repository.findByKeycloakId(keycloakId).map(CandidatResponse::from).stream().toList();
    }

    public CandidatResponse trouver(UUID id) {
        return CandidatResponse.from(chercher(id));
    }

    public CandidatResponse trouverParKeycloakId(String keycloakId) {
        return repository.findByKeycloakId(keycloakId)
                .map(CandidatResponse::from)
                .orElseThrow(() -> new ResourceNotFoundException("Aucun candidat pour cet identifiant Keycloak"));
    }

    @Transactional
    public CandidatResponse modifierProfil(UUID id, ProfilCandidatRequest request) {
        Candidat candidat = chercher(id);
        String email = normaliser(request.email());
        if (repository.existsByEmailAndIdNot(email, id)) {
            throw new ConflictException("Cet email est déjà utilisé");
        }
        candidat.setNom(request.nom().trim());
        candidat.setPrenom(request.prenom().trim());
        candidat.setEmail(email);
        candidat.setTelephone(request.telephone());
        candidat.setTitre(request.titre());
        candidat.setVille(request.ville());
        candidat.setDisponibilite(request.disponibilite());
        candidat.setLienProfil(request.lienProfil());
        candidat.remplacerCompetences(request.competences() == null ? List.of()
                : request.competences().stream().map(String::trim).toList());
        candidat.remplacerFormations(request.formations() == null ? List.of()
                : request.formations().stream().map(FormationDto::toEntity).toList());
        candidat.remplacerExperiences(request.experiences() == null ? List.of()
                : request.experiences().stream().map(ExperienceDto::toEntity).toList());
        candidat.remplacerProjets(request.projets() == null ? List.of()
                : request.projets().stream().map(ProjetDto::toEntity).toList());
        if (request.notifStatuts() != null) {
            candidat.setNotifStatuts(request.notifStatuts());
        }
        if (request.notifRecommandations() != null) {
            candidat.setNotifRecommandations(request.notifRecommandations());
        }
        return CandidatResponse.from(candidat);
    }

    @Transactional
    public CandidatResponse definirCv(UUID id, CvRequest request) {
        Candidat candidat = chercher(id);
        // Le fichier doit exister dans stockage-service et être de type CV (appel OpenFeign)
        FichierDto fichier = fichiers.getFichierByIdStrict(request.cvId());
        if (!"CV".equals(fichier.type())) {
            throw new RequeteInvalideException("Le fichier indiqué n'est pas un CV");
        }
        candidat.setCvId(request.cvId());
        return CandidatResponse.from(candidat);
    }

    @Transactional
    public CandidatResponse retirerCv(UUID id) {
        Candidat candidat = chercher(id);
        candidat.setCvId(null);
        return CandidatResponse.from(candidat);
    }

    @Transactional
    public CandidatResponse changerActivation(UUID id, boolean actif) {
        Candidat candidat = chercher(id);
        candidat.setActif(actif);
        return CandidatResponse.from(candidat);
    }

    @Transactional
    public void supprimer(UUID id) {
        Candidat candidat = chercher(id);
        if (candidatureRepository.existsByCandidatId(id)) {
            throw new ConflictException("Ce candidat a des candidatures : désactivez son compte au lieu de le supprimer");
        }
        repository.delete(candidat);
    }

    private Candidat chercher(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Candidat introuvable : " + id));
    }

    private String normaliser(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    /**
     * Profil de l'utilisateur connecté. Au premier passage d'un compte Keycloak (inscription),
     * le profil candidat est créé automatiquement à partir des informations du jeton.
     */
    @Transactional
    public CandidatResponse moi(Identite identite) {
        var existant = repository.findByKeycloakId(identite.id());
        if (existant.isPresent()) {
            return CandidatResponse.from(existant.get());
        }
        String email = normaliser(identite.email());
        var parEmail = repository.findByEmail(email);
        if (parEmail.isPresent()) {
            parEmail.get().setKeycloakId(identite.id());
            return CandidatResponse.from(parEmail.get());
        }
        String prenom = identite.prenom().isBlank() ? "Candidat" : identite.prenom().trim();
        String nom = identite.nom().isBlank() ? "-" : identite.nom().trim();
        Candidat cree = new Candidat(identite.id(), nom, prenom, email, null);
        return CandidatResponse.from(repository.save(cree));
    }
}
