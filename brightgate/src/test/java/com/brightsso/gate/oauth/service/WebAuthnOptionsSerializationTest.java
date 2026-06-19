package com.brightsso.gate.oauth.service;

import com.webauthn4j.converter.util.ObjectConverter;
import com.webauthn4j.data.PublicKeyCredentialDescriptor;
import com.webauthn4j.data.PublicKeyCredentialRequestOptions;
import com.webauthn4j.data.PublicKeyCredentialType;
import com.webauthn4j.data.UserVerificationRequirement;
import com.webauthn4j.data.client.challenge.DefaultChallenge;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertTrue;

class WebAuthnOptionsSerializationTest {

    private final ObjectConverter objectConverter = new ObjectConverter();

    @Test
    void authenticationOptionsSerializeAllowCredentialIdsForBrowser() {
        byte[] credentialId = new byte[]{1, 2, 3, 4, 5};
        PublicKeyCredentialRequestOptions options = new PublicKeyCredentialRequestOptions(
                new DefaultChallenge("challenge-bytes".getBytes()),
                60_000L,
                "localhost",
                List.of(new PublicKeyCredentialDescriptor(
                        PublicKeyCredentialType.PUBLIC_KEY,
                        credentialId,
                        Set.of()
                )),
                UserVerificationRequirement.PREFERRED,
                null
        );

        @SuppressWarnings("unchecked")
        Map<String, Object> json = objectConverter.getJsonConverter().readValue(
                objectConverter.getJsonConverter().writeValueAsString(options),
                Map.class
        );

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> allowCredentials = (List<Map<String, Object>>) json.get("allowCredentials");
        Object id = allowCredentials.get(0).get("id");
        assertTrue(id instanceof String, "Expected base64url string, got: " + id.getClass());
    }
}
