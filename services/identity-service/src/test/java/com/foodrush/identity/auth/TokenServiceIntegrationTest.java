package com.foodrush.identity.auth;

import com.foodrush.identity.AbstractIntegrationTest;
import com.foodrush.identity.config.JwtProperties;
import com.foodrush.identity.user.Role;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwsHeader;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TokenServiceIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    TokenService tokenService;

    @Autowired
    JwtDecoder jwtDecoder;

    @Autowired
    JwtEncoder jwtEncoder;

    @Autowired
    JwtProperties props;

    @Test
    void issuedTokenVerifiesAndCarriesExpectedClaims() {
        UUID userId = UUID.randomUUID();

        TokenResponse response = tokenService.issueAccessToken(userId, Role.CUSTOMER);
        Jwt jwt = jwtDecoder.decode(response.accessToken());

        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.expiresIn()).isEqualTo(props.accessTokenTtl().toSeconds());
        assertThat(jwt.getSubject()).isEqualTo(userId.toString());
        assertThat(jwt.getClaimAsString("iss")).isEqualTo(props.issuer());
        assertThat(jwt.getId()).isNotBlank();
        assertThat(jwt.getClaimAsStringList("roles")).containsExactly("CUSTOMER");
        assertThat(Duration.between(jwt.getIssuedAt(), jwt.getExpiresAt()))
                .isEqualTo(props.accessTokenTtl());
    }

    @Test
    void headerNamesAlgorithmAndKeyId() {
        TokenResponse response = tokenService.issueAccessToken(UUID.randomUUID(), Role.ADMIN);

        Jwt jwt = jwtDecoder.decode(response.accessToken());

        assertThat(jwt.getHeaders().get("alg")).hasToString("RS256");
        assertThat(jwt.getHeaders().get("kid")).isEqualTo(props.keyId());
    }

    @Test
    void rejectsTokenWhosePayloadWasTamperedWith() {
        String token = tokenService.issueAccessToken(UUID.randomUUID(), Role.CUSTOMER).accessToken();

        // An attacker edits the payload to grant themselves ADMIN, keeping the old signature.
        String[] parts = token.split("\\.");
        String payload = new String(Base64.getUrlDecoder().decode(parts[1]), StandardCharsets.UTF_8);
        String forged = payload.replace("CUSTOMER", "ADMIN");
        parts[1] = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(forged.getBytes(StandardCharsets.UTF_8));
        String tampered = String.join(".", parts);

        assertThat(forged).isNotEqualTo(payload);
        assertThatThrownBy(() -> jwtDecoder.decode(tampered)).isInstanceOf(JwtException.class);
    }

    @Test
    void rejectsExpiredToken() {
        Instant longAgo = Instant.now().minus(Duration.ofHours(1));
        String token = signedToken(props.issuer(), longAgo, longAgo.plus(Duration.ofMinutes(15)));

        assertThatThrownBy(() -> jwtDecoder.decode(token)).isInstanceOf(JwtException.class);
    }

    @Test
    void rejectsTokenFromAnotherIssuer() {
        Instant now = Instant.now();
        String token = signedToken("someone-else", now, now.plus(Duration.ofMinutes(15)));

        assertThatThrownBy(() -> jwtDecoder.decode(token)).isInstanceOf(JwtException.class);
    }

    private String signedToken(String issuer, Instant issuedAt, Instant expiresAt) {
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .subject(UUID.randomUUID().toString())
                .issuedAt(issuedAt)
                .expiresAt(expiresAt)
                .build();
        JwsHeader header = JwsHeader.with(SignatureAlgorithm.RS256).keyId(props.keyId()).build();
        return jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }
}
