package com.emsi.notificationservice.inbox;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

public interface ProcessedEventRepository extends JpaRepository<ProcessedEvent, UUID> {

    /** Insertion atomique : 1 si l'événement est nouveau, 0 s'il était déjà là (aucune exception, la transaction reste saine). */
    @Modifying
    @Query(value = "insert into processed_event (event_id, traite_le) values (:id, now()) on conflict (event_id) do nothing",
            nativeQuery = true)
    int inserer(@Param("id") UUID id);
}
