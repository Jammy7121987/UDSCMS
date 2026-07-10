package ke.university.udscms;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.retry.annotation.EnableRetry;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * University Digital Student Clearance Management System (UDSCMS).
 * <p>
 * Entry point for the Spring Boot application. See UDSCMS-005 (System
 * Architecture Document) and UDSCMS-011 (Backend Software Architecture)
 * for the architectural rationale behind the module layout.
 */
@SpringBootApplication
@EnableAsync
@EnableScheduling
@EnableCaching
@EnableRetry
public class UdscmsApplication {

    public static void main(String[] args) {
        SpringApplication.run(UdscmsApplication.class, args);
    }
}
