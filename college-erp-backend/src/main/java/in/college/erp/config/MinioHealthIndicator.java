package in.college.erp.config;

import io.minio.BucketExistsArgs;
import io.minio.MinioClient;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

@Component
public class MinioHealthIndicator implements HealthIndicator {

    private final MinioClient minioClient;
    private final MinioProperties properties;

    public MinioHealthIndicator(MinioClient minioClient, MinioProperties properties) {
        this.minioClient = minioClient;
        this.properties = properties;
    }

    @Override
    public Health health() {
        try {
            boolean exists = minioClient.bucketExists(
                    BucketExistsArgs.builder().bucket(properties.getBucketName()).build()
            );
            return Health.up()
                    .withDetail("bucket", properties.getBucketName())
                    .withDetail("bucketExists", exists)
                    .withDetail("endpoint", properties.getEndpoint())
                    .build();
        } catch (Exception e) {
            return Health.down(e)
                    .withDetail("endpoint", properties.getEndpoint())
                    .build();
        }
    }
}
