package com.factura.sistemafactura.service.sunat;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadObjectRequest;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;

import javax.annotation.PreDestroy;

@Service
public class S3SunatEvidenceStore implements SunatEvidenceStore {

    private static final Logger log = LoggerFactory.getLogger(S3SunatEvidenceStore.class);

    private final String bucket;
    private final S3Client s3Client;

    public S3SunatEvidenceStore(
            @Value("${aws.region:}") String region,
            @Value("${aws.s3.bucket:}") String bucket,
            @Value("${aws.accessKey:${aws.access-key:}}") String accessKey,
            @Value("${aws.secretKey:${aws.secret-key:}}") String secretKey) {
        if (!StringUtils.hasText(region)) {
            throw new IllegalStateException("AWS region no configurada (aws.region)");
        }
        if (!StringUtils.hasText(bucket)) {
            throw new IllegalStateException("Bucket S3 no configurado (aws.s3.bucket)");
        }
        if (!StringUtils.hasText(accessKey) || !StringUtils.hasText(secretKey)) {
            throw new IllegalStateException("AWS accessKey/secretKey no configurados (aws.accessKey/aws.secretKey)");
        }
        this.bucket = bucket.trim();
        AwsBasicCredentials credentials = AwsBasicCredentials.create(accessKey.trim(), secretKey.trim());
        this.s3Client = S3Client.builder()
                .region(Region.of(region.trim()))
                .credentialsProvider(StaticCredentialsProvider.create(credentials))
                .build();
    }

    @Override
    public void putBytes(String key, byte[] data, String contentType) {
        if (!StringUtils.hasText(key) || data == null) {
            throw new IllegalArgumentException("Key o data invalidos para S3");
        }
        PutObjectRequest.Builder requestBuilder = PutObjectRequest.builder()
                .bucket(bucket)
                .key(key);
        if (StringUtils.hasText(contentType)) {
            requestBuilder.contentType(contentType);
        }
        try {
            s3Client.putObject(requestBuilder.build(), RequestBody.fromBytes(data));
        } catch (Exception ex) {
            log.error("[SUNAT_EVIDENCE_S3_PUT] key={} error={}", key, ex.getMessage(), ex);
            throw new RuntimeException("No se pudo guardar evidencia en S3", ex);
        }
    }

    @Override
    public byte[] getBytes(String key) {
        if (!StringUtils.hasText(key)) {
            throw new IllegalArgumentException("Key invalida para S3");
        }
        try {
            return s3Client.getObjectAsBytes(GetObjectRequest.builder()
                    .bucket(bucket)
                    .key(key)
                    .build()).asByteArray();
        } catch (Exception ex) {
            log.error("[SUNAT_EVIDENCE_S3_GET] key={} error={}", key, ex.getMessage(), ex);
            throw new RuntimeException("No se pudo leer evidencia desde S3", ex);
        }
    }

    @Override
    public boolean exists(String key) {
        if (!StringUtils.hasText(key)) {
            return false;
        }
        try {
            s3Client.headObject(HeadObjectRequest.builder()
                    .bucket(bucket)
                    .key(key)
                    .build());
            return true;
        } catch (NoSuchKeyException ex) {
            return false;
        } catch (S3Exception ex) {
            if (ex.statusCode() == 404) {
                return false;
            }
            throw ex;
        }
    }

    @PreDestroy
    public void close() {
        if (s3Client != null) {
            s3Client.close();
        }
    }
}
