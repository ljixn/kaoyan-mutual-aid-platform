package com.qing.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;

class PasswordServiceTest {

    private final PasswordService passwordService = new PasswordService(new BCryptPasswordEncoder());

    @Test
    void recognizesLegacyPlaintextPasswordsForUpgradeAfterLogin() {
        assertThat(passwordService.matches("legacy-password", "legacy-password")).isTrue();
        assertThat(passwordService.needsUpgrade("legacy-password")).isTrue();
    }

    @Test
    void doesNotUpgradeBcryptHashesAgain() {
        String hash = passwordService.encode("current-password");

        assertThat(passwordService.matches("current-password", hash)).isTrue();
        assertThat(passwordService.needsUpgrade(hash)).isFalse();
    }
}
