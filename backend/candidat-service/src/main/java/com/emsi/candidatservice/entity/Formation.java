package com.emsi.candidatservice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

@Embeddable
public record Formation(
        @Column(name = "titre", nullable = false, length = 200) String titre,
        @Column(name = "periode", length = 50) String periode,
        @Column(name = "lieu", length = 200) String lieu) {
}
