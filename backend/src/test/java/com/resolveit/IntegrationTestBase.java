package com.resolveit;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jayway.jsonpath.JsonPath;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.testcontainers.DockerClientFactory;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Shared setup for integration tests: the whole app runs against a real PostgreSQL (Docker),
 * and {@link MockMvc} sends HTTP requests to it without a network.
 *
 * <p>Tests create users with random emails, so they never interfere with each other even though
 * they share one database. Test classes are skipped (not failed) when Docker isn't running;
 * annotate them with {@code @EnabledIf("com.resolveit.IntegrationTestBase#dockerAvailable")}.
 */
@SpringBootTest(properties = {
        "resolveit.jwt.secret=integration-test-only-secret-0123456789-abcdefghijklmnop",
        "resolveit.bootstrap-admin.email=" + IntegrationTestBase.ADMIN_EMAIL,
        "resolveit.bootstrap-admin.password=" + IntegrationTestBase.ADMIN_PASSWORD,
        "resolveit.demo-data.enabled=false"
})
@AutoConfigureMockMvc
@Import(TestcontainersConfig.class)
public abstract class IntegrationTestBase {

    static final String ADMIN_EMAIL = "admin@integration.resolveit.dev";
    static final String ADMIN_PASSWORD = "integration-admin-pass-1";
    protected static final String PASSWORD = "Password123";

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected ObjectMapper objectMapper;

    /** Used by @EnabledIf on each integration test class. */
    public static boolean dockerAvailable() {
        try {
            return DockerClientFactory.instance().isDockerAvailable();
        } catch (Throwable e) {
            return false;
        }
    }

    /** A logged-in test user. */
    protected record Session(long userId, String email, String token) {
        public String bearer() {
            return "Bearer " + token;
        }
    }

    protected String json(Object body) throws Exception {
        return objectMapper.writeValueAsString(body);
    }

    protected MockHttpServletRequestBuilder withJson(MockHttpServletRequestBuilder request, Object body) throws Exception {
        return request.contentType(MediaType.APPLICATION_JSON).content(json(body));
    }

    protected Session registerEmployee() throws Exception {
        String email = "user-" + UUID.randomUUID() + "@example.com";
        MvcResult result = mockMvc.perform(withJson(post("/api/auth/register"),
                        Map.of("fullName", "Test Employee", "email", email, "password", PASSWORD)))
                .andExpect(status().isCreated())
                .andReturn();
        return sessionFrom(result, email);
    }

    protected Session login(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(withJson(post("/api/auth/login"),
                        Map.of("email", email, "password", password)))
                .andExpect(status().isOk())
                .andReturn();
        return sessionFrom(result, email);
    }

    protected Session admin() throws Exception {
        return login(ADMIN_EMAIL, ADMIN_PASSWORD);
    }

    /** Register a user, have the admin promote them, then log in again to get a token with the new role. */
    protected Session registerAgent() throws Exception {
        Session user = registerEmployee();
        mockMvc.perform(withJson(patch("/api/admin/users/" + user.userId()), Map.of("role", "AGENT"))
                        .header("Authorization", admin().bearer()))
                .andExpect(status().isOk());
        return login(user.email(), PASSWORD);
    }

    protected long categoryId(String name, Session session) throws Exception {
        String body = mockMvc.perform(get("/api/categories").header("Authorization", session.bearer()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        List<Integer> ids = JsonPath.read(body, "$[?(@.name == '" + name + "')].id");
        return ids.getFirst();
    }

    protected static <T> T read(MvcResult result, String path) throws Exception {
        return JsonPath.read(result.getResponse().getContentAsString(), path);
    }

    private Session sessionFrom(MvcResult result, String email) throws Exception {
        Number id = read(result, "$.user.id");
        String token = read(result, "$.token");
        return new Session(id.longValue(), email, token);
    }
}
