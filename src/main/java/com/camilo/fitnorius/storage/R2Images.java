package com.camilo.fitnorius.storage;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.auth.credentials.*;
import software.amazon.awssdk.core.checksums.RequestChecksumCalculation;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;

import java.io.IOException;
import java.net.URI;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

@Service
@ConditionalOnProperty(name="image.storage", havingValue="r2")
public class R2Images implements ImageStorage, AutoCloseable {
    private final S3Client client;
    private final String bucket;

    public R2Images(@Value("${R2_ACCOUNT_ID}") String account, @Value("${R2_BUCKET}") String bucket,
                    @Value("${R2_ACCESS_KEY_ID}") String key, @Value("${R2_SECRET_ACCESS_KEY}") String secret) {
        if (!account.matches("[a-f0-9]{32}") || bucket.isBlank() || key.isBlank() || secret.isBlank())
            throw new IllegalArgumentException("Configuración R2 incompleta");
        this.bucket = bucket;
        client = S3Client.builder().endpointOverride(URI.create("https://" + account + ".r2.cloudflarestorage.com"))
                .region(Region.of("auto")).credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(key.trim(), secret.trim())))
                .serviceConfiguration(S3Configuration.builder().pathStyleAccessEnabled(true)
                        .chunkedEncodingEnabled(false).build())
                .requestChecksumCalculation(RequestChecksumCalculation.WHEN_REQUIRED).build();
    }

    public Stored upload(MultipartFile file, String folder) throws IOException {
        String type = file.getContentType().toLowerCase(Locale.ROOT);
        String format = type.equals("image/jpeg") ? "jpg" : type.substring(6);
        String prefix = folder.isEmpty() ? "fitnorius/images" : folder.replaceAll("/+$", "");
        String key = prefix + "/" + UUID.randomUUID() + "." + format;
        byte[] bytes = file.getBytes();
        try {
            client.putObject(b -> b.bucket(bucket).key(key).contentType(type)
                    .cacheControl("public, max-age=31536000, immutable"), RequestBody.fromBytes(bytes));
        } catch (software.amazon.awssdk.core.exception.SdkException e) {
            throw new IOException("Error al guardar la imagen en R2", e);
        }
        return new Stored("/api/media/" + key, "r2:" + key, format, null, null, bytes.length, Instant.now().toString());
    }

    public static boolean validKey(String key) {
        return key.matches("fitnorius/(products|categories|banner|promo-banner|promotion-popup|images)(/gallery)?/[a-zA-Z0-9_-]+\\.(jpg|jpeg|png|gif|avif|webp)");
    }

    public byte[] read(String key) {
        return client.getObjectAsBytes(b -> b.bucket(bucket).key(key)).asByteArray();
    }

    public void delete(String id) throws IOException {
        if (!id.startsWith("r2:") || !validKey(id.substring(3))) return;
        try {
            client.deleteObject(b -> b.bucket(bucket).key(id.substring(3)));
        } catch (software.amazon.awssdk.core.exception.SdkException e) {
            throw new IOException("Error al eliminar la imagen en R2", e);
        }
    }

    public void close() { client.close(); }
}
