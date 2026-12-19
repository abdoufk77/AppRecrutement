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
import com.emsi.candidatservice.feignclient.FichierRequest;
import com.emsi.candidatservice.repository.CandidatRepository;
import com.emsi.candidatservice.repository.CandidatureRepository;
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
    private final FichierRequest fichierRequest;

    public CandidatService(CandidatRepository repository, CandidatureRepository candidatureRepository,
                           FichierRequest fichierRequest) {
        this.repository = repository;
        this.candidatureRepository = candidatureRepository;
        this.fichierRequest = fichierRequest;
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

    public List<CandidatResponse> lister(Boolean actif) {
        List<Candidat> candidats = (actif == null) ? repository.findAll() : repository.findByActif(actif);
        return candidats.stream().map(CandidatResponse::from).toList();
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
        FichierDto fichier = fichierRequest.getFichierById(request.cvId());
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
}
