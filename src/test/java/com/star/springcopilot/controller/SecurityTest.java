package com.star.springcopilot.controller;

import com.star.springcopilot.TestcontainersConfiguration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.startsWith;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * What each role may do. Only the signature check is faked: the tokens have the claims Keycloak sends.
 * Not transactional, because the history's username is set when the app starts its own transaction.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class SecurityTest {

    private static final String STUDENT = """
            {"firstName": "Meera", "lastName": "SecurityTest", "className": "9B"}""";

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @MockitoBean JwtDecoder decoder;

    @BeforeEach
    void tokens() {
        when(decoder.decode(anyString())).thenThrow(new BadJwtException("bad signature"));
        for (String role : List.of("viewer", "admin", "offline_access")) {
            doReturn(Jwt.withTokenValue(role).header("alg", "RS256")
                    .claim("preferred_username", "some-" + role)
                    .claim("realm_access", Map.of("roles", List.of(role))).build()).when(decoder).decode(role);
        }
    }

    @AfterEach
    void cleanUp() {
        jdbc.update("DELETE FROM student WHERE last_name = 'SecurityTest'");
        jdbc.update("DELETE FROM change_history");
    }

    private static MockHttpServletRequestBuilder as(String token, MockHttpServletRequestBuilder request) {
        return request.header("Authorization", "Bearer " + token);
    }

    private static MockHttpServletRequestBuilder addStudent() {
        return post("/api/students").contentType(MediaType.APPLICATION_JSON).content(STUDENT);
    }

    @ParameterizedTest
    @ValueSource(strings = {"/actuator/health", "/actuator/health/readiness", "/v3/api-docs", "/swagger-ui/index.html"})
    void openToEveryone(String url) throws Exception {
        mvc.perform(get(url)).andExpect(status().isOk());
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/teachers", "/api/students", "/api/classrooms/9A/students", "/actuator/env", "/anything"})
    void everythingElseNeedsALogin(String url) throws Exception {
        mvc.perform(get(url))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", startsWith("Bearer")))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.detail").value("Sign in first: send a valid token from Keycloak"));
    }

    @Test
    void rejectsAForgedToken() throws Exception {
        mvc.perform(as("forged", get("/api/teachers"))).andExpect(status().isUnauthorized());
    }

    @Test
    void viewerCanReadButNotChange() throws Exception {
        mvc.perform(as("viewer", get("/api/teachers"))).andExpect(status().isOk());
        mvc.perform(as("viewer", get("/api/classrooms/9A/students"))).andExpect(status().isOk());

        mvc.perform(as("viewer", addStudent()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.detail").value("Your role does not allow this"));
        mvc.perform(as("viewer", delete("/api/students/1"))).andExpect(status().isForbidden());
        mvc.perform(as("viewer", delete("/api/teachers/1"))).andExpect(status().isForbidden());
        mvc.perform(as("viewer", put("/api/classrooms/9A/class-teacher/1"))).andExpect(status().isForbidden());
        mvc.perform(as("viewer", get("/actuator/env"))).andExpect(status().isForbidden());

        assertThat(jdbc.queryForObject("SELECT count(*) FROM student", Long.class)).isEqualTo(80);
    }

    @Test
    void userWithoutAClassroomRoleCanDoNothing() throws Exception {
        mvc.perform(as("offline_access", get("/api/teachers"))).andExpect(status().isForbidden());
    }

    @Test
    void adminChangesAreRecordedUnderTheirName() throws Exception {
        mvc.perform(as("admin", get("/actuator/env"))).andExpect(status().isOk());
        mvc.perform(as("admin", addStudent())).andExpect(status().isCreated());
        Long id = jdbc.queryForObject("SELECT id FROM student WHERE last_name = 'SecurityTest'", Long.class);
        mvc.perform(as("admin", delete("/api/students/" + id))).andExpect(status().isNoContent());
        jdbc.update("UPDATE teacher SET first_name = 'Anita' || ' ' WHERE id = 1");  // directly, as in DBeaver
        jdbc.update("UPDATE teacher SET first_name = 'Anita' WHERE id = 1");

        assertThat(jdbc.queryForList("SELECT action || ' ' || coalesce(app_user, '-') FROM change_history ORDER BY id", String.class))
                .containsExactly("INSERT some-admin", "DELETE some-admin", "UPDATE -", "UPDATE -");
    }
}
