package com.emsi.stockageservice.dto;

/** Contenu binaire d'un fichier prêt à être renvoyé au client. */
public record FichierContenu(String nomFichier, String contentType, byte[] donnees) {
}
