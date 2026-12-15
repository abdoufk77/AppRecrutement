package com.emsi.stockageservice.service;

import com.emsi.stockageservice.dto.FichierContenu;
import com.emsi.stockageservice.dto.FichierResponse;
import com.emsi.stockageservice.entity.Fichier;
import com.emsi.stockageservice.enums.TypeFichier;
import com.emsi.stockageservice.exception.RequeteInvalideException;
import com.emsi.stockageservice.exception.ResourceNotFoundException;
import com.emsi.stockageservice.exception.StockageException;
import com.emsi.stockageservice.repository.FichierRepository;
import com.emsi.stockageservice.storage.ObjetStockage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
public class FichierService {

    private static final Set<String> TYPES_CV_AUTORISES = Set.of(
            "application/pdf",
            "application/msword",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document");

    private static final Pattern EXTENSION = Pattern.compile("\\.[a-z0-9]{1,10}$");

    private final FichierRepository repository;
    private final ObjetStockage stockage;
    private final String bucketCv;
    private final String bucketDocuments;

    public FichierService(FichierRepository repository,
                          ObjetStockage stockage,
                          @Value("${stockage.bucket.cv}") String bucketCv,
                          @Value("${stockage.bucket.documents}") String bucketDocuments) {
        this.repository = repository;
        this.stockage = stockage;
        this.bucketCv = bucketCv;
        this.bucketDocuments = bucketDocuments;
    }

    /** Dépose le contenu dans le stockage objet puis enregistre les métadonnées (avec compensation). */
    public FichierResponse televerser(MultipartFile fichier, TypeFichier type) {
        if (fichier == null || fichier.isEmpty()) {
            throw new RequeteInvalideException("Le fichier est vide ou absent");
        }
        String contentType = contentTypeValide(fichier.getContentType());
        if (type == TypeFichier.CV && !cvAutorise(contentType)) {
            throw new RequeteInvalideException("Un CV doit être au format PDF, DOC ou DOCX");
        }

        String nom = nomPropre(fichier.getOriginalFilename());
        String bucket = (type == TypeFichier.CV) ? bucketCv : bucketDocuments;
        String cle = UUID.randomUUID() + extension(nom);

        try (InputStream contenu = fichier.getInputStream()) {
            stockage.deposer(bucket, cle, contenu, fichier.getSize(), contentType);
        } catch (IOException e) {
            throw new StockageException("Lecture du fichier reçu impossible", e);
        }

        try {
            return FichierResponse.from(repository.save(
                    new Fichier(nom, bucket, cle, type, contentType, fichier.getSize())));
        } catch (RuntimeException e) {
            try {
                stockage.supprimer(bucket, cle); // évite un objet orphelin
            } catch (RuntimeException ignore) {
                // l'erreur d'origine est la plus utile
            }
            throw e;
        }
    }

    public List<FichierResponse> lister(TypeFichier type) {
        List<Fichier> fichiers = (type == null)
                ? repository.findAllByOrderByDateUploadDesc()
                : repository.findByTypeOrderByDateUploadDesc(type);
        return fichiers.stream().map(FichierResponse::from).toList();
    }

    public FichierResponse trouver(UUID id) {
        return FichierResponse.from(chercher(id));
    }

    public FichierContenu telecharger(UUID id) {
        Fichier f = chercher(id);
        byte[] donnees = stockage.lire(f.getBucket(), f.getCleObjet());
        return new FichierContenu(f.getNomFichier(), f.getContentType(), donnees);
    }

    public void supprimer(UUID id) {
        Fichier f = chercher(id);
        stockage.supprimer(f.getBucket(), f.getCleObjet());
        repository.delete(f);
    }

    private Fichier chercher(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Fichier introuvable : " + id));
    }

    private static boolean cvAutorise(String contentType) {
        return TYPES_CV_AUTORISES.contains(contentType);
    }

    private static String contentTypeValide(String contentType) {
        if (contentType == null || contentType.isBlank()) {
            return MediaType.APPLICATION_OCTET_STREAM_VALUE;
        }
        try {
            MediaType mt = MediaType.parseMediaType(contentType);
            return mt.getType() + "/" + mt.getSubtype();
        } catch (RuntimeException e) {
            return MediaType.APPLICATION_OCTET_STREAM_VALUE;
        }
    }

    /** Ne garde que le nom du fichier (sans chemin) et borne sa longueur. */
    private static String nomPropre(String original) {
        String nom = (original == null) ? "" : original.replace('\\', '/');
        nom = nom.substring(nom.lastIndexOf('/') + 1).trim();
        if (nom.isEmpty()) {
            nom = "fichier";
        }
        return nom.length() > 255 ? nom.substring(nom.length() - 255) : nom;
    }

    private static String extension(String nom) {
        var m = EXTENSION.matcher(nom.toLowerCase(Locale.ROOT));
        return m.find() ? m.group() : "";
    }
}
