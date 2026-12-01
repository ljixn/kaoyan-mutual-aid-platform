package com.qing;

import org.junit.jupiter.api.Test;

class HelpPostgraduateApplicationTests {

    @Test
    void applicationEntryPointIsAvailable() throws Exception {
        org.junit.jupiter.api.Assertions.assertNotNull(HelpPostgraduateApplication.class.getMethod("main", String[].class));
    }

}
