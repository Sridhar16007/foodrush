package com.foodrush.identity.user;

import com.foodrush.identity.AbstractIntegrationTest;
import com.foodrush.identity.auth.TokenService;
import com.foodrush.identity.config.JwtProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

class MeEndpointIntegrationTest extends AbstractIntegrationTest {

    private static final Pattern TOKEN = Pattern.compile("\"accessToken\":\"([^\"]+)\"");

    @Autowired
    MockMvcTester mvc;

    @Autowired
    UserRepository userRepository;

    @Autowired
    TokenService tokenService;

    @Autowired
    JwtEncoder jwtEncoder;

    @Autowired
    JwtProperties props;

    @BeforeEach
    void cleanDatabase() {
        userRepository.deleteAll();
    }

    private MvcTestResult getMe(String token) {
        var request = mvc.get().uri("/api/v1/users/me");
        if (token != null) {
            request.header("Authorization", "Bearer " + token);
        }
        return request.exchange();
    }

    @Test
    void registerLoginThenReadOwnProfile() throws Exception {
        mvc.post().uri("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"sri@example.com","password":"Secret#123","fullName":"Sri Test"}
                        """)
                .exchange();

        MvcTestResult login = mvc.post().uri("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"sri@example.com","password":"Secret#123"}
                        """)
                .exchange();
        Matcher matcher = TOKEN.matcher(login.getResponse().getContentAsString());
        assertThat(matcher.find()).isTrue();

        MvcTestResult me = getMe(matcher.group(1));

        assertThat(me).hasStatus(HttpStatus.OK);
        assertThat(me).bodyJson().extractingPath("$.email").isEqualTo("sri@example.com");
        assertThat(me).bodyText().doesNotContain("password");
    }

    @Test
    void rejectsRequestWithoutToken() {
        MvcTestResult result = getMe(null);

        assertThat(result).hasStatus(HttpStatus.UNAUTHORIZED);
        assertThat(result.getResponse().getHeader("WWW-Authenticate")).startsWith("Bearer");
    }

    @Test
    void rejectsGarbageToken() {
        assertThat(getMe("not.a.jwt")).hasStatus(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void rejectsExpiredToken() {
        Instant longAgo = Instant.now().minus(Duration.ofHours(1));
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(props.issuer())
                .subject(UUID.randomUUID().toString())
                .issuedAt(longAgo)
                .expiresAt(longAgo.plus(Duration.ofMinutes(15)))
                .build();
        JwsHeader header = JwsHeader.with(SignatureAlgorithm.RS256).keyId(props.keyId()).build();
        String expired = jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();

        assertThat(getMe(expired)).hasStatus(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void returns404ForValidTokenOfUnknownUser() {
        String token = tokenService.issueAccessToken(UUID.randomUUID(), Role.CUSTOMER).accessToken();

        assertThat(getMe(token)).hasStatus(HttpStatus.NOT_FOUND);
    }
}
