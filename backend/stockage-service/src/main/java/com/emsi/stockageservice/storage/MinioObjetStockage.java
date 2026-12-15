package com.emsi.stockageservice.storage;

import com.emsi.stockageservice.exception.StockageException;
import io.minio.BucketExistsArgs;
import io.minio.GetObjectArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import org.springframework.stereotype.Component;

import java.io.InputStream;

/** Implémentation pour tout serveur compatible S3 (MinIO, SeaweedFS, Garage...). */
@Component
public class MinioObjetStockage implements ObjetStockage {

    private final MinioClient client;

    public MinioObjetStockage(MinioClient client) {
        this.client = client;
    }

    @Override
    public void deposer(String bucket, String cle, InputStream contenu, long taille, String contentType) {
        try {
            assurerBucket(bucket);
            client.putObject(PutObjectArgs.builder()
                    .bucket(bucket)
                    .object(cle)
                    .stream(contenu, taille, -1)
                    .contentType(contentType)
                    .build());
        } catch (Exception e) {
            throw new StockageException("Échec du dépôt de l'objet " + bucket + "/" + cle, e);
        }
    }

    @Override
    public byte[] lire(String bucket, String cle) {
        try (InputStream in = client.getObject(GetObjectArgs.builder().bucket(bucket).object(cle).build())) {
            return in.readAllBytes();
        } catch (Exception e) {
            throw new StockageException("Échec de la lecture de l'objet " + bucket + "/" + cle, e);
        }
    }

    @Override
    public void supprimer(String bucket, String cle) {
        try {
            client.removeObject(RemoveObjectArgs.builder().bucket(bucket).object(cle).build());
        } catch (Exception e) {
            throw new StockageException("Échec de la suppression de l'objet " + bucket + "/" + cle, e);
        }
    }

    /** Création paresseuse : le service démarre même si le stockage objet n'est pas encore prêt. */
    private void assurerBucket(String bucket) throws Exception {
        if (!client.bucketExists(BucketExistsArgs.builder().bucket(bucket).build())) {
            client.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
        }
    }
}
