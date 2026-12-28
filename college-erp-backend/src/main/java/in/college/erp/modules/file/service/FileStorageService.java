package in.college.erp.modules.file.service;

import in.college.erp.common.exception.ResourceNotFoundException;
import in.college.erp.config.MinioProperties;
import io.minio.BucketExistsArgs;
import io.minio.GetObjectArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.StatObjectArgs;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

@Service
@RequiredArgsConstructor
@Slf4j
public class FileStorageService {

    private static final Path LOCAL_STORAGE_ROOT = Paths.get("uploads").toAbsolutePath().normalize();

    private final MinioClient minioClient;
    private final MinioProperties minioProperties;

    public record StoredFile(byte[] content, String contentType, String filename) {}

    public String store(String rawObjectName, MultipartFile file) {
        String objectName = sanitizeObjectName(rawObjectName);
        String contentType = file.getContentType() != null ? file.getContentType() : "application/octet-stream";

        try (InputStream is = file.getInputStream()) {
            ensureBucketExists();
            minioClient.putObject(
                    PutObjectArgs.builder()
                            .bucket(minioProperties.getBucketName())
                            .object(objectName)
                            .stream(is, file.getSize(), -1)
                            .contentType(contentType)
                            .build()
            );
            return "/api/v1/files/" + objectName;
        } catch (Exception e) {
            log.warn("MinIO upload failed or unavailable ({}). Saving file to local uploads directory.", e.getMessage());
            try {
                Path target = resolveLocalPath(objectName);
                Files.createDirectories(target.getParent());
                Files.write(target, file.getBytes());
                return "/api/v1/files/" + objectName;
            } catch (IOException ioEx) {
                throw new IllegalStateException("Failed to store uploaded file", ioEx);
            }
        }
    }

    public StoredFile load(String rawObjectName) {
        String objectName = sanitizeObjectName(rawObjectName);
        String filename = Paths.get(objectName).getFileName().toString();

        try {
            var stat = minioClient.statObject(
                    StatObjectArgs.builder()
                            .bucket(minioProperties.getBucketName())
                            .object(objectName)
                            .build()
            );
            try (InputStream is = minioClient.getObject(
                    GetObjectArgs.builder()
                            .bucket(minioProperties.getBucketName())
                            .object(objectName)
                            .build()
            )) {
                String contentType = stat.contentType() != null ? stat.contentType() : guessContentType(filename);
                return new StoredFile(is.readAllBytes(), contentType, filename);
            }
        } catch (Exception minioEx) {
            Path localPath = resolveLocalPath(objectName);
            if (Files.exists(localPath) && Files.isRegularFile(localPath)) {
                try {
                    String contentType = Files.probeContentType(localPath);
                    if (contentType == null) {
                        contentType = guessContentType(filename);
                    }
                    return new StoredFile(Files.readAllBytes(localPath), contentType, filename);
                } catch (IOException ioEx) {
                    throw new IllegalStateException("Failed to read stored file", ioEx);
                }
            }
            throw new ResourceNotFoundException("File", "path", objectName);
        }
    }

    public String sanitizeObjectName(String rawObjectName) {
        if (rawObjectName == null || rawObjectName.isBlank()) {
            throw new IllegalArgumentException("File path must not be empty");
        }
        String normalized = rawObjectName.replace('\\', '/').replaceAll("^/+", "");
        if (normalized.contains("..") || normalized.startsWith("/")) {
            throw new IllegalArgumentException("Invalid file path");
        }
        return normalized;
    }

    private Path resolveLocalPath(String objectName) {
        Path resolved = LOCAL_STORAGE_ROOT.resolve(objectName).normalize();
        if (!resolved.startsWith(LOCAL_STORAGE_ROOT)) {
            throw new IllegalArgumentException("Invalid storage path");
        }
        return resolved;
    }

    private void ensureBucketExists() throws Exception {
        boolean exists = minioClient.bucketExists(
                BucketExistsArgs.builder().bucket(minioProperties.getBucketName()).build()
        );
        if (!exists) {
            minioClient.makeBucket(
                    MakeBucketArgs.builder().bucket(minioProperties.getBucketName()).build()
            );
        }
    }

    private String guessContentType(String filename) {
        String lower = filename.toLowerCase();
        if (lower.endsWith(".png")) return "image/png";
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) return "image/jpeg";
        if (lower.endsWith(".webp")) return "image/webp";
        if (lower.endsWith(".pdf")) return "application/pdf";
        return "application/octet-stream";
    }
}
