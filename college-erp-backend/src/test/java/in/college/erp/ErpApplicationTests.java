package in.college.erp;

import in.college.erp.config.MinioProperties;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ErpApplicationTests {

    @Test
    void contextLoads() {
        // Basic starter test
    }

    @Test
    void testBcryptPasswordMatches() {
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(12);
        String hash = encoder.encode("Admin@123456");
        System.out.println("GENERATED_BCRYPT_HASH: " + hash);
        assertTrue(encoder.matches("Admin@123456", hash));
    }

    @Test
    void testMinioPropertiesDefaults() {
        MinioProperties properties = new MinioProperties();
        assertNotNull(properties.getEndpoint());
        assertNotNull(properties.getAccessKey());
        assertNotNull(properties.getSecretKey());
        assertNotNull(properties.getBucketName());
    }
}

