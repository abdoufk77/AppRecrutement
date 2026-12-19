package com.emsi.notificationservice.repository;

import com.emsi.notificationservice.entity.Notification;
import com.emsi.notificationservice.enums.TypeNotification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface NotificationRepository extends JpaRepository<Notification, UUID> {

    List<Notification> findByDestinataireIdOrderByDateCreationDesc(String destinataireId);

    List<Notification> findByDestinataireIdAndLueOrderByDateCreationDesc(String destinataireId, boolean lue);

    List<Notification> findByDestinataireIdAndTypeOrderByDateCreationDesc(String destinataireId, TypeNotification type);

    List<Notification> findByDestinataireIdAndLueAndTypeOrderByDateCreationDesc(
            String destinataireId, boolean lue, TypeNotification type);

    long countByDestinataireIdAndLue(String destinataireId, boolean lue);

    @Modifying
    @Query("update Notification n set n.lue = true where n.destinataireId = :destinataireId and n.lue = false")
    int marquerToutesLues(@Param("destinataireId") String destinataireId);
}
