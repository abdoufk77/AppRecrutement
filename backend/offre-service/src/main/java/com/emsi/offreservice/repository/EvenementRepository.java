package com.emsi.offreservice.repository;

import com.emsi.offreservice.entity.Evenement;
import com.emsi.offreservice.enums.TypeEvenement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public interface EvenementRepository extends JpaRepository<Evenement, UUID> {

    List<Evenement> findAllByOrderByDateEvenementAsc();

    List<Evenement> findByTypeOrderByDateEvenementAsc(TypeEvenement type);

    List<Evenement> findByDateEvenementGreaterThanEqualOrderByDateEvenementAsc(LocalDateTime date);

    List<Evenement> findByTypeAndDateEvenementGreaterThanEqualOrderByDateEvenementAsc(
            TypeEvenement type, LocalDateTime date);
}
