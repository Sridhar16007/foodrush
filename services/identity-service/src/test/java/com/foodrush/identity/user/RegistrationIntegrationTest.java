package com.foodrush.identity.user;

import com.foodrush.identity.TestcontainersConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import static org.assertj.core.api.Assertions.assertThat;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
class RegistrationIntegrationTest {

    @Autowired
    MockMvcTester mvc;

    @Autowired
    UserRepository userRepository;

    @BeforeEach
    void cleanDatabase() {
        userRepository.deleteAll();
    }

    private MvcTestResult register(String json) {
        return mvc.post()
                .uri("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json)
                .exchange();
    }

    @Test
    void registersCustomerWithHashedPassword() {
        MvcTestResult result = register("""
                {"email":"Sri@Example.com","password":"Secret#123","fullName":"  Sri Test  "}
                """);

        assertThat(result).hasStatus(HttpStatus.CREATED);
        assertThat(result).bodyJson().extractingPath("$.email").isEqualTo("sri@example.com");
        assertThat(result).bodyJson().extractingPath("$.role").isEqualTo("CUSTOMER");
        assertThat(result).bodyText().doesNotContain("Secret#123").doesNotContain("password");

        User saved = userRepository.findByEmail("sri@example.com").orElseThrow();
        assertThat(saved.getPasswordHash()).isNotEqualTo("Secret#123").startsWith("{bcrypt}");
        assertThat(saved.getFullName()).isEqualTo("Sri Test");
    }

    @Test
    void rejectsDuplicateEmailIgnoringCase() {
        register("""
                {"email":"sri@example.com","password":"Secret#123","fullName":"Sri"}
                """);

        MvcTestResult second = register("""
                {"email":"SRI@EXAMPLE.COM","password":"Other#4567","fullName":"Sri Two"}
                """);

        assertThat(second).hasStatus(HttpStatus.CONFLICT);
        assertThat(userRepository.count()).isEqualTo(1);
    }

    @Test
    void rejectsInvalidInputWithFieldErrors() {
        MvcTestResult result = register("""
                {"email":"not-an-email","password":"123","fullName":""}
                """);

        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(result).bodyJson().extractingPath("$.errors.email").isNotNull();
        assertThat(result).bodyJson().extractingPath("$.errors.password").isNotNull();
        assertThat(result).bodyJson().extractingPath("$.errors.fullName").isNotNull();
        assertThat(userRepository.count()).isZero();
    }

    @Test
    void rejectsAdminRole() {
        MvcTestResult result = register("""
                {"email":"boss@example.com","password":"Secret#123","fullName":"Boss","role":"ADMIN"}
                """);

        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(userRepository.count()).isZero();
    }

    @Test
    void rejectsUnknownRole() {
        MvcTestResult result = register("""
                {"email":"x@example.com","password":"Secret#123","fullName":"X","role":"WIZARD"}
                """);

        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(userRepository.count()).isZero();
    }

    @Test
    void rejectsPasswordLongerThan72Characters() {
        String tooLong = "a".repeat(73);

        MvcTestResult result = register(
                "{\"email\":\"long@example.com\",\"password\":\"" + tooLong + "\",\"fullName\":\"Long\"}");

        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(userRepository.count()).isZero();
    }
}
