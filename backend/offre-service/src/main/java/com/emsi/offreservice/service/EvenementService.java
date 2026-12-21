package com.emsi.offreservice.service;

import com.emsi.offreservice.dto.EvenementRequest;
import com.emsi.offreservice.dto.EvenementResponse;
import com.emsi.offreservice.entity.Evenement;
import com.emsi.offreservice.enums.TypeEvenement;
import com.emsi.offreservice.exception.ResourceNotFoundException;
import com.emsi.offreservice.repository.EvenementRepository;
import com.emsi.offreservice.repository.InscriptionEvenementRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class EvenementService {

    private final EvenementRepository repository;

    private final InscriptionEvenementRepository inscriptions;

    public EvenementService(EvenementRepository repository,
                            InscriptionEvenementRepository inscriptions) {
        this.repository = repository;
        this.inscriptions = inscriptions;
    }

    @Transactional
    public EvenementResponse creer(EvenementRequest request) {
        Evenement evenement = new Evenement(request.titre().trim(), request.organisateur().trim(),
                request.type(), request.dateEvenement(), request.lieu().trim(), request.enLigne(),
                request.description());
        return EvenementResponse.from(repository.save(evenement));
    }

    /** @param aVenir true = uniquement les événements dont la date n'est pas passée */
    public List<EvenementResponse> lister(TypeEvenement type, Boolean aVenir) {
        boolean futurs = Boolean.TRUE.equals(aVenir);
        LocalDateTime maintenant = LocalDateTime.now();
        List<Evenement> resultat;
        if (type != null && futurs) {
            resultat = repository.findByTypeAndDateEvenementGreaterThanEqualOrderByDateEvenementAsc(type, maintenant);
        } else if (type != null) {
            resultat = repository.findByTypeOrderByDateEvenementAsc(type);
        } else if (futurs) {
            resultat = repository.findByDateEvenementGreaterThanEqualOrderByDateEvenementAsc(maintenant);
        } else {
            resultat = repository.findAllByOrderByDateEvenementAsc();
        }
        return resultat.stream().map(EvenementResponse::from).toList();
    }

    public EvenementResponse trouver(UUID id) {
        return EvenementResponse.from(chercher(id));
    }

    @Transactional
    public EvenementResponse modifier(UUID id, EvenementRequest request) {
        Evenement evenement = chercher(id);
        evenement.setTitre(request.titre().trim());
        evenement.setOrganisateur(request.organisateur().trim());
        evenement.setType(request.type());
        evenement.setDateEvenement(request.dateEvenement());
        evenement.setLieu(request.lieu().trim());
        evenement.setEnLigne(request.enLigne());
        evenement.setDescription(request.description());
        return EvenementResponse.from(evenement);
    }

    @Transactional
    public void supprimer(UUID id) {
        Evenement evenement = chercher(id);
        inscriptions.deleteByEvenementId(id);
        repository.delete(evenement);
    }

    private Evenement chercher(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Événement introuvable : " + id));
    }
}
