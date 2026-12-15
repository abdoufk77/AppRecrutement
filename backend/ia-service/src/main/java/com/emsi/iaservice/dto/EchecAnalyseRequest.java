package com.emsi.iaservice.dto;

import jakarta.validation.constraints.Size;

/** Motif optionnel de l'échec d'une analyse. */
public record EchecAnalyseRequest(@Size(max = 2000) String motif) {
}
