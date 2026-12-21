package com.emsi.stockageservice.service;

import com.emsi.stockageservice.security.Acces;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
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
        Acces acces = Acces.courant();
        if (type == TypeFichier.PHOTO && !contentTypeImage(fichier)) {
            throw new RequeteInvalideException("Une photo doit être une image (PNG, JPEG, WEBP ou GIF)");
        }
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
            Fichier nouveau = new Fichier(nom, bucket, cle, type, contentType, fichier.getSize());
            nouveau.setProprietaire(acces.id());
            FichierResponse reponse = FichierResponse.from(repository.save(nouveau));
            if (type == TypeFichier.PHOTO && acces.id() != null) {
                // une seule photo de profil par utilisateur : les précédentes sont remplacées
                for (Fichier ancien : repository.findByProprietaireAndType(acces.id(), TypeFichier.PHOTO)) {
                    if (!ancien.getId().equals(nouveau.getId())) {
                        supprimerObjetEtLigne(ancien);
                    }
                }
            }
            return reponse;
        } catch (RuntimeException e) {
            try {
                stockage.supprimer(bucket, cle); // évite un objet orphelin
            } catch (RuntimeException ignore) {
                // l'erreur d'origine est la plus utile
            }
            throw e;
        }
    }

    /** Un utilisateur ne liste que ses fichiers ; l'administrateur et les appels internes voient tout. */
    public Page<FichierResponse> lister(TypeFichier type, Pageable pageable) {
        Acces acces = Acces.courant();
        Page<Fichier> page;
        if (acces.toutPermis()) {
            page = type == null ? repository.findAll(pageable) : repository.findByType(type, pageable);
        } else if (acces.recruteur() && type == TypeFichier.CV) {
            page = repository.findByType(type, pageable); // les recruteurs consultent les CV des candidats
        } else if (acces.id() == null) {
            throw Acces.interdit("Authentification requise");
        } else {
            page = type == null ? repository.findByProprietaire(acces.id(), pageable)
                    : repository.findByProprietaireAndType(acces.id(), type, pageable);
        }
        return page.map(FichierResponse::from);
    }

    public FichierResponse trouver(UUID id) {
        return FichierResponse.from(lisible(chercher(id)));
    }

    public FichierContenu telecharger(UUID id) {
        Fichier f = lisible(chercher(id));
        byte[] donnees = stockage.lire(f.getBucket(), f.getCleObjet());
        return new FichierContenu(f.getNomFichier(), f.getContentType(), donnees);
    }

    /** Photo de profil d'un utilisateur (visible par tout utilisateur connecté). */
    public FichierContenu telechargerPhoto(String proprietaire) {
        Acces.courant().exigerConnecte();
        Fichier f = repository.findFirstByProprietaireAndTypeOrderByDateUploadDesc(proprietaire, TypeFichier.PHOTO)
                .orElseThrow(() -> new ResourceNotFoundException("Aucune photo pour cet utilisateur"));
        byte[] donnees = stockage.lire(f.getBucket(), f.getCleObjet());
        return new FichierContenu(f.getNomFichier(), f.getContentType(), donnees);
    }

    public void supprimer(UUID id) {
        Fichier f = chercher(id);
        Acces acces = Acces.courant();
        if (!acces.toutPermis() && (f.getProprietaire() == null || !f.getProprietaire().equals(acces.id()))) {
            throw Acces.interdit("Ce fichier ne vous appartient pas");
        }
        supprimerObjetEtLigne(f);
    }

    private void supprimerObjetEtLigne(Fichier f) {
        stockage.supprimer(f.getBucket(), f.getCleObjet());
        repository.delete(f);
    }

    /**
     * Lecture : propriétaire, administrateur ou appel interne ; les recruteurs peuvent lire les CV et pièces
     * jointes des candidatures ; les fichiers antérieurs sans propriétaire restent lisibles (compatibilité).
     */
    private Fichier lisible(Fichier f) {
        Acces acces = Acces.courant();
        if (acces.toutPermis() || f.getProprietaire() == null || f.getProprietaire().equals(acces.id())) {
            return f;
        }
        if (acces.recruteur() && f.getType() != TypeFichier.PHOTO) {
            return f;
        }
        throw Acces.interdit("Ce fichier ne vous appartient pas");
    }

    private boolean contentTypeImage(MultipartFile fichier) {
        String ct = fichier == null ? null : fichier.getContentType();
        return ct != null && (ct.equals("image/png") || ct.equals("image/jpeg") || ct.equals("image/webp") || ct.equals("image/gif"));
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
