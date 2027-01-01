package com.resolveit.auth;

import com.resolveit.IntegrationTestBase;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIf;

import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@EnabledIf("com.resolveit.IntegrationTestBase#dockerAvailable")
class AuthIntegrationTest extends IntegrationTestBase {

    @Test
    void registerLoginAndFetchProfile() throws Exception {
        Session session = registerEmployee();

        mockMvc.perform(get("/api/users/me").header("Authorization", session.bearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(session.email()))
                .andExpect(jsonPath("$.role").value("EMPLOYEE"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void registrationCannotChooseARole() throws Exception {
        String email = "sneaky-" + UUID.randomUUID() + "@example.com";
        mockMvc.perform(withJson(post("/api/auth/register"),
                        Map.of("fullName", "Sneaky", "email", email, "password", PASSWORD, "role", "ADMIN")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.user.role").value("EMPLOYEE"));
    }

    @Test
    void duplicateEmailIsRejected() throws Exception {
        Session existing = registerEmployee();
        mockMvc.perform(withJson(post("/api/auth/register"),
                        Map.of("fullName", "Copy", "email", existing.email().toUpperCase(), "password", PASSWORD)))
                .andExpect(status().isConflict());
    }

    @Test
    void weakPasswordFailsValidationWithFieldDetails() throws Exception {
        mockMvc.perform(withJson(post("/api/auth/register"),
                        Map.of("fullName", "Weak", "email", "weak-" + UUID.randomUUID() + "@example.com",
                                "password", "short")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[*].field", hasItem("password")));
    }

    @Test
    void wrongPasswordIsUnauthorized() throws Exception {
        Session session = registerEmployee();
        mockMvc.perform(withJson(post("/api/auth/login"), Map.of("email", session.email(), "password", "Wrong12345")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid email or password"));
    }

    @Test
    void requestsWithoutAValidTokenAreUnauthorized() throws Exception {
        mockMvc.perform(get("/api/incidents")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/incidents").header("Authorization", "Bearer not-a-real-token"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void employeesCannotReachAdminEndpoints() throws Exception {
        Session employee = registerEmployee();
        mockMvc.perform(get("/api/reports/summary").header("Authorization", employee.bearer()))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/users").header("Authorization", employee.bearer()))
                .andExpect(status().isForbidden());
    }

    @Test
    void deactivatedUsersAreLockedOutImmediately() throws Exception {
        Session employee = registerEmployee();
        mockMvc.perform(withJson(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                                .patch("/api/admin/users/" + employee.userId()), Map.of("active", false))
                        .header("Authorization", admin().bearer()))
                .andExpect(status().isOk());

        // Their old token is still cryptographically valid, but the server checks the database.
        mockMvc.perform(get("/api/users/me").header("Authorization", employee.bearer()))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(withJson(post("/api/auth/login"), Map.of("email", employee.email(), "password", PASSWORD)))
                .andExpect(status().isUnauthorized());
    }
}
