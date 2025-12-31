package com.factura.sistemafactura.service.impl;

import com.factura.sistemafactura.service.storage.StorageService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3ClientBuilder;
import software.amazon.awssdk.services.s3.model.HeadObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetUrlRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;

import javax.annotation.PreDestroy;
import java.io.IOException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class S3StorageServiceImpl implements StorageService {

    private static final Logger log = LoggerFactory.getLogger(S3StorageServiceImpl.class);

    private final String bucket;
    private final String publicBaseUrl;
    private final S3Client s3Client;
    private final S3Presigner presigner;

    public S3StorageServiceImpl(
            @Value("${aws.region:}") String region,
            @Value("${aws.s3.bucket:}") String bucket,
            @Value("${aws.accessKey:${aws.access-key:}}") String accessKey,
            @Value("${aws.secretKey:${aws.secret-key:}}") String secretKey,
            @Value("${aws.s3.publicBaseUrl:${aws.s3.base-url:}}") String publicBaseUrl) {
        if (!StringUtils.hasText(region)) {
            throw new IllegalStateException("AWS region no configurada (aws.region)");
        }
        if (!StringUtils.hasText(bucket)) {
            throw new IllegalStateException("Bucket S3 no configurado (aws.s3.bucket)");
        }
        if (!StringUtils.hasText(accessKey) || !StringUtils.hasText(secretKey)) {
            throw new IllegalStateException("Credenciales AWS no configuradas (aws.accessKey/aws.secretKey)");
        }
        this.bucket = bucket.trim();
        this.publicBaseUrl = publicBaseUrl != null ? publicBaseUrl.trim() : "";
        S3ClientBuilder builder = S3Client.builder().region(Region.of(region.trim()));
        AwsBasicCredentials creds = AwsBasicCredentials.create(accessKey.trim(), secretKey.trim());
        builder.credentialsProvider(StaticCredentialsProvider.create(creds));
        this.s3Client = builder.build();
        this.presigner = S3Presigner.builder()
                .region(Region.of(region.trim()))
                .credentialsProvider(StaticCredentialsProvider.create(creds))
                .build();
    }

    @Override
    public String upload(MultipartFile file, String folder) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("No se envió archivo");
        }
        String key = buildKey(folder, file);
        String contentType = file.getContentType() != null ? file.getContentType().toLowerCase(Locale.ROOT) : "";
        PutObjectRequest.Builder requestBuilder = PutObjectRequest.builder()
                .bucket(bucket)
                .key(key);
        if (StringUtils.hasText(contentType)) {
            requestBuilder.contentType(contentType);
        }
        try {
            s3Client.putObject(requestBuilder.build(), RequestBody.fromBytes(file.getBytes()));
        } catch (IOException ex) {
            log.error("[S3_UPLOAD] Error leyendo archivo para subir key={}", key, ex);
            throw new RuntimeException("No se pudo leer el archivo para subir", ex);
        } catch (Exception ex) {
            log.error("[S3_UPLOAD] Error subiendo archivo key={}", key, ex);
            throw new RuntimeException("Error al subir archivo a S3", ex);
        }
        return buildPublicUrl(key);
    }

    @Override
    public String presignGetUrl(String key, int durationMinutes) {
        if (!StringUtils.hasText(key)) {
            throw new IllegalArgumentException("Key inválida para presign");
        }
        int safeMinutes = Math.max(1, durationMinutes);
        try {
            GetObjectRequest getObjectRequest = GetObjectRequest.builder()
                    .bucket(bucket)
                    .key(key)
                    .build();
            GetObjectPresignRequest presignRequest = GetObjectPresignRequest.builder()
                    .getObjectRequest(getObjectRequest)
                    .signatureDuration(Duration.ofMinutes(safeMinutes))
                    .build();
            return presigner.presignGetObject(presignRequest).url().toString();
        } catch (Exception ex) {
            log.error("[S3_PRESIGN] Error generando URL firmada key={}", key, ex);
            throw new RuntimeException("No se pudo generar URL firmada para la imagen", ex);
        }
    }

    @Override
    public void headObject(String key) {
        if (!StringUtils.hasText(key)) {
            throw new IllegalArgumentException("Key inválida para head");
        }
        try {
            s3Client.headObject(HeadObjectRequest.builder()
                    .bucket(bucket)
                    .key(key)
                    .build());
        } catch (S3Exception ex) {
            String code = ex.awsErrorDetails() != null ? ex.awsErrorDetails().errorCode() : null;
            log.warn("[S3_HEAD] Error head key={} status={} code={}", key, ex.statusCode(), code);
            throw ex;
        }
    }

    @Override
    public void deleteObject(String key) {
        if (!StringUtils.hasText(key)) {
            throw new IllegalArgumentException("Key inválida para delete");
        }
        try {
            s3Client.deleteObject(DeleteObjectRequest.builder()
                    .bucket(bucket)
                    .key(key)
                    .build());
        } catch (S3Exception ex) {
            String code = ex.awsErrorDetails() != null ? ex.awsErrorDetails().errorCode() : null;
            log.warn("[S3_DELETE] Error delete key={} status={} code={}", key, ex.statusCode(), code);
            throw ex;
        } catch (Exception ex) {
            log.error("[S3_DELETE] Error delete key={}", key, ex);
            throw ex;
        }
    }

    private String buildKey(String folder, MultipartFile file) {
        String safeFolder = normalizeFolder(folder);
        String ext = resolveExtension(file);
        String filename = UUID.randomUUID().toString();
        if (StringUtils.hasText(ext)) {
            filename = filename + "." + ext.toLowerCase(Locale.ROOT);
        }
        if (!StringUtils.hasText(safeFolder)) {
            return filename;
        }
        return safeFolder + "/" + filename;
    }

    private String buildPublicUrl(String key) {
        if (StringUtils.hasText(publicBaseUrl)) {
            return joinUrl(publicBaseUrl, key);
        }
        return s3Client.utilities().getUrl(GetUrlRequest.builder()
                .bucket(bucket)
                .key(key)
                .build()).toExternalForm();
    }

    private String joinUrl(String base, String key) {
        String cleanBase = base.endsWith("/") ? base.substring(0, base.length() - 1) : base;
        String cleanKey = key.startsWith("/") ? key.substring(1) : key;
        return cleanBase + "/" + cleanKey;
    }

    private String resolveExtension(MultipartFile file) {
        String filename = StringUtils.cleanPath(file.getOriginalFilename() != null ? file.getOriginalFilename() : "");
        String ext = StringUtils.getFilenameExtension(filename);
        if (StringUtils.hasText(ext)) {
            return ext;
        }
        String contentType = file.getContentType() != null ? file.getContentType().toLowerCase(Locale.ROOT) : "";
        if ("image/jpeg".equals(contentType) || "image/jpg".equals(contentType)) {
            return "jpg";
        }
        if ("image/png".equals(contentType)) {
            return "png";
        }
        if ("image/webp".equals(contentType)) {
            return "webp";
        }
        return "";
    }

    private String normalizeFolder(String folder) {
        if (!StringUtils.hasText(folder)) {
            return "";
        }
        String normalized = folder.trim().replace("\\", "/");
        normalized = normalized.replaceAll("/+", "/");
        if (normalized.startsWith("/")) {
            normalized = normalized.substring(1);
        }
        if (normalized.endsWith("/")) {
            normalized = normalized.substring(0, normalized.length() - 1);
        }
        String[] parts = normalized.split("/");
        List<String> safe = new ArrayList<>();
        for (String part : parts) {
            if (!StringUtils.hasText(part) || ".".equals(part) || "..".equals(part)) {
                continue;
            }
            safe.add(part);
        }
        return String.join("/", safe);
    }

    @PreDestroy
    public void close() {
        if (s3Client != null) {
            s3Client.close();
        }
        if (presigner != null) {
            presigner.close();
        }
    }
}
