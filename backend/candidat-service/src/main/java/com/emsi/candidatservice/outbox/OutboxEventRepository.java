package com.emsi.candidatservice.outbox;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface OutboxEventRepository extends JpaRepository<OutboxEvent, Long> {

    /** Lignes à envoyer, plus anciennes que la limite (le filtre d'âge évite de doubler l'envoi après commit). */
    @Query("select o from OutboxEvent o where o.statut = 0 and o.creeLe < :limite order by o.creeLe")
    List<OutboxEvent> enAttente(@Param("limite") Instant limite, Pageable pageable);

    /** Passage 0 -> 1 ; ne touche une ligne qu'une fois (0 ligne si déjà marquée). */
    @Modifying
    @Query("update OutboxEvent o set o.statut = 1, o.envoyeLe = :quand where o.id = :id and o.statut = 0")
    int marquerEnvoye(@Param("id") Long id, @Param("quand") Instant quand);
}
