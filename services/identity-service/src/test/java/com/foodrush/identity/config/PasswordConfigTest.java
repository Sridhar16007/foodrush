package com.foodrush.identity.config;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;

class PasswordConfigTest {

    private final PasswordEncoder encoder = new PasswordConfig().passwordEncoder();

    @Test
    void hashIsNotThePlainPassword() {
        String hash = encoder.encode("Secret#123");

        assertThat(hash).isNotEqualTo("Secret#123");
        assertThat(hash).startsWith("{bcrypt}");
    }

    @Test
    void samePasswordProducesDifferentHashes() {
        String first = encoder.encode("Secret#123");
        String second = encoder.encode("Secret#123");

        assertThat(first).isNotEqualTo(second);
    }

    @Test
    void matchesOnlyTheCorrectPassword() {
        String hash = encoder.encode("Secret#123");

        assertThat(encoder.matches("Secret#123", hash)).isTrue();
        assertThat(encoder.matches("secret#123", hash)).isFalse();
    }
}
