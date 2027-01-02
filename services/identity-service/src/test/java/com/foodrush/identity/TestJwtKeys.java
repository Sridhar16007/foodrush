package com.foodrush.identity;

import org.springframework.test.context.DynamicPropertyRegistry;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;

/** Generates a throwaway RSA key pair once per test JVM and points the app at it. */
public final class TestJwtKeys {

    private static final Path DIR = createKeys();

    private TestJwtKeys() {
    }

    public static void register(DynamicPropertyRegistry registry) {
        registry.add("foodrush.jwt.private-key", () -> DIR.resolve("private.pem").toUri().toString());
        registry.add("foodrush.jwt.public-key", () -> DIR.resolve("public.pem").toUri().toString());
    }

    private static Path createKeys() {
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(2048);
            KeyPair pair = generator.generateKeyPair();

            Path dir = Files.createTempDirectory("foodrush-test-keys");
            dir.toFile().deleteOnExit();
            write(dir.resolve("private.pem"), "PRIVATE KEY", pair.getPrivate().getEncoded());
            write(dir.resolve("public.pem"), "PUBLIC KEY", pair.getPublic().getEncoded());
            return dir;
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void write(Path file, String label, byte[] der) throws IOException {
        String base64 = Base64.getMimeEncoder(64, "\n".getBytes(StandardCharsets.US_ASCII))
                .encodeToString(der);
        String pem = "-----BEGIN " + label + "-----\n" + base64 + "\n-----END " + label + "-----\n";
        Files.writeString(file, pem);
        file.toFile().deleteOnExit();
    }
}
