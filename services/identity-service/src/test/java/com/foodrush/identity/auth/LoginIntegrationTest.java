package com.foodrush.identity.auth;

import com.foodrush.identity.AbstractIntegrationTest;
import com.foodrush.identity.user.Role;
import com.foodrush.identity.user.User;
import com.foodrush.identity.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

class LoginIntegrationTest extends AbstractIntegrationTest {

    private static final Pattern TOKEN = Pattern.compile("\"accessToken\":\"([^\"]+)\"");

    @Autowired
    MockMvcTester mvc;

    @Autowired
    UserRepository userRepository;

    @Autowired
    PasswordEncoder passwordEncoder;

    @Autowired
    JwtDecoder jwtDecoder;

    private User savedUser;

    @BeforeEach
    void createUser() {
        userRepository.deleteAll();
        savedUser = userRepository.save(new User(
                "sri@example.com", passwordEncoder.encode("Secret#123"), "Sri Test", Role.CUSTOMER));
    }

    private MvcTestResult login(String email, String password) {
        return mvc.post()
                .uri("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}")
                .exchange();
    }

    private static String body(MvcTestResult result) throws Exception {
        return result.getResponse().getContentAsString();
    }

    @Test
    void returnsVerifiableTokenForValidCredentials() throws Exception {
        MvcTestResult result = login("sri@example.com", "Secret#123");

        assertThat(result).hasStatus(HttpStatus.OK);
        Matcher matcher = TOKEN.matcher(body(result));
        assertThat(matcher.find()).isTrue();

        Jwt jwt = jwtDecoder.decode(matcher.group(1));
        assertThat(jwt.getSubject()).isEqualTo(savedUser.getId().toString());
        assertThat(jwt.getClaimAsStringList("roles")).containsExactly("CUSTOMER");
    }

    @Test
    void emailMatchingIgnoresCaseAndSurroundingSpaces() {
        MvcTestResult result = login("  SRI@Example.COM ", "Secret#123");

        assertThat(result).hasStatus(HttpStatus.OK);
    }

    @Test
    void wrongPasswordAndUnknownEmailGiveIdenticalResponses() throws Exception {
        MvcTestResult wrongPassword = login("sri@example.com", "Wrong#1234");
        MvcTestResult unknownEmail = login("nobody@example.com", "Secret#123");

        assertThat(wrongPassword).hasStatus(HttpStatus.UNAUTHORIZED);
        assertThat(unknownEmail).hasStatus(HttpStatus.UNAUTHORIZED);
        assertThat(body(wrongPassword)).isEqualTo(body(unknownEmail));
    }

    @Test
    void disabledAccountIsForbiddenOnlyWithCorrectPassword() {
        savedUser.disable();
        userRepository.save(savedUser);

        assertThat(login("sri@example.com", "Secret#123")).hasStatus(HttpStatus.FORBIDDEN);
        assertThat(login("sri@example.com", "Wrong#1234")).hasStatus(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void rejectsBlankFields() {
        MvcTestResult result = login("", "");

        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
    }
}
