package com.brightsso.lumenid;

import org.junit.jupiter.api.Test;

import java.net.URI;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BrightPlateformConfigTest {

    @Test
    void createsConfigWithRequiredFields() {
        BrightPlateformConfig config = new BrightPlateformConfig(
                URI.create("http://localhost:8080"),
                "brightstatus-local",
                URI.create("http://localhost:3000/callback")
        );

        assertEquals("brightstatus-local", config.clientId());
    }

    @Test
    void rejectsNullIssuer() {
        assertThrows(NullPointerException.class, () -> new BrightPlateformConfig(
                null,
                "client",
                URI.create("http://localhost/callback")
        ));
    }
}
