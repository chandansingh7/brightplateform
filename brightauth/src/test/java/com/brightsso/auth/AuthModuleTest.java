package com.brightsso.auth;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AuthModuleTest {

    @Test
    void moduleNameIsBrightAuth() {
        assertEquals("brightauth", AuthModule.MODULE_NAME);
    }
}
