package com.emsi.candidatservice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

@Embeddable
public record ExperienceProfessionnelle(
        @Column(name = "poste", nullable = false, length = 200) String poste,
        @Column(name = "entreprise", length = 200) String entreprise,
        @Column(name = "periode", length = 50) String periode,
        @Column(name = "description", columnDefinition = "TEXT") String description) {
}
