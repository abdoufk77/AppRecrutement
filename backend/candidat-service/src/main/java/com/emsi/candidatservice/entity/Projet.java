package com.emsi.candidatservice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

@Embeddable
public record Projet(
        @Column(name = "titre", nullable = false, length = 200) String titre,
        @Column(name = "description", columnDefinition = "TEXT") String description) {
}
