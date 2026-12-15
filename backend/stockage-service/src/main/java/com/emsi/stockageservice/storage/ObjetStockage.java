package com.emsi.stockageservice.storage;

import java.io.InputStream;

/** Abstraction du stockage objet (S3 / MinIO), pour pouvoir le remplacer ou le simuler dans les tests. */
public interface ObjetStockage {

    void deposer(String bucket, String cle, InputStream contenu, long taille, String contentType);

    byte[] lire(String bucket, String cle);

    void supprimer(String bucket, String cle);
}
