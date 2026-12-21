package com.emsi.stockageservice.controller;

import com.emsi.stockageservice.dto.FichierContenu;
import com.emsi.stockageservice.dto.FichierResponse;
import com.emsi.stockageservice.enums.TypeFichier;
import com.emsi.stockageservice.service.FichierService;
import org.springframework.http.ContentDisposition;
import com.emsi.stockageservice.pagination.Pagination;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/fichiers")
public class FichierController {

    private final FichierService service;

    public FichierController(FichierService service) {
        this.service = service;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<FichierResponse> televerser(@RequestParam("fichier") MultipartFile fichier,
                                                      @RequestParam("type") TypeFichier type) {
        FichierResponse cree = service.televerser(fichier, type);
        return ResponseEntity.created(URI.create("/api/fichiers/" + cree.id())).body(cree);
    }

    @GetMapping
    public ResponseEntity<List<FichierResponse>> lister(@RequestParam(name = "type", required = false) TypeFichier type,
                                                        @RequestParam(name = "page", required = false) Integer page,
                                                        @RequestParam(name = "taille", required = false) Integer taille) {
        return Pagination.reponse(service.lister(type,
                Pagination.de(page, taille, Sort.by(Sort.Direction.DESC, "dateUpload").and(Sort.by("id")))));
    }

    @GetMapping("/{id}")
    public FichierResponse trouver(@PathVariable("id") UUID id) {
        return service.trouver(id);
    }

    @GetMapping("/{id}/contenu")
    public ResponseEntity<byte[]> telecharger(@PathVariable("id") UUID id) {
        FichierContenu contenu = service.telecharger(id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(contenu.contentType()))
                .contentLength(contenu.donnees().length)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(contenu.nomFichier(), StandardCharsets.UTF_8).build().toString())
                .body(contenu.donnees());
    }

    /** Photo de profil d'un utilisateur, désignée par son identifiant Keycloak. */
    @GetMapping("/photo/{proprietaire}")
    public ResponseEntity<byte[]> photo(@PathVariable("proprietaire") String proprietaire) {
        FichierContenu contenu = service.telechargerPhoto(proprietaire);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(contenu.contentType()))
                .contentLength(contenu.donnees().length)
                .header(HttpHeaders.CACHE_CONTROL, "private, max-age=60")
                .body(contenu.donnees());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable("id") UUID id) {
        service.supprimer(id);
    }
}
