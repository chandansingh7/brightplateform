package com.brightsso.gate;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

@SpringBootTest
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:brightgate;MODE=PostgreSQL",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false",
        "bright.plateform.jwt-secret=test-jwt-secret-with-at-least-32-characters-long",
        "bright.plateform.mfa-encryption-key=test-mfa-encryption-key-with-32-bytes-min!!"
})
class BrightGateApplicationTest {

    @Test
    void contextLoads() {
    }
}
