package com.brightsso.lumenid;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InMemoryTokenStoreTest {

    private InMemoryTokenStore store;

    @BeforeEach
    void setUp() {
        store = new InMemoryTokenStore();
    }

    @Test
    void savesAndRetrievesTokens() {
        store.save("session-1", "access-abc", "refresh-xyz");

        assertEquals("access-abc", store.getAccessToken("session-1").orElseThrow());
        assertEquals("refresh-xyz", store.getRefreshToken("session-1").orElseThrow());
    }

    @Test
    void clearRemovesTokens() {
        store.save("session-1", "access-abc", "refresh-xyz");
        store.clear("session-1");

        assertTrue(store.getAccessToken("session-1").isEmpty());
        assertTrue(store.getRefreshToken("session-1").isEmpty());
    }
}
