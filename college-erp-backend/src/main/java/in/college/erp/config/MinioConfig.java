package in.college.erp.config;

import io.minio.BucketExistsArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class MinioConfig {

    private static final Logger log = LoggerFactory.getLogger(MinioConfig.class);

    @Bean
    public MinioClient minioClient(MinioProperties properties) {
        log.info("Initializing MinIO client with endpoint: {}", properties.getEndpoint());
        MinioClient client = MinioClient.builder()
                .endpoint(properties.getEndpoint())
                .credentials(properties.getAccessKey(), properties.getSecretKey())
                .build();

        try {
            boolean found = client.bucketExists(
                    BucketExistsArgs.builder().bucket(properties.getBucketName()).build()
            );
            if (!found) {
                log.info("Creating default MinIO bucket: {}", properties.getBucketName());
                client.makeBucket(
                        MakeBucketArgs.builder().bucket(properties.getBucketName()).build()
                );
            } else {
                log.info("MinIO bucket '{}' already exists.", properties.getBucketName());
            }
        } catch (Exception e) {
            log.warn("MinIO bucket initialization deferred or endpoint unreachable on startup: {}", e.getMessage());
        }

        return client;
    }
}
