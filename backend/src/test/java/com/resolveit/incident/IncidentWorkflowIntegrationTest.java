package com.resolveit.incident;

import com.resolveit.IntegrationTestBase;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIf;
import org.springframework.test.web.servlet.MvcResult;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** End-to-end ticket scenarios through the real API, security and database. */
@EnabledIf("com.resolveit.IntegrationTestBase#dockerAvailable")
class IncidentWorkflowIntegrationTest extends IntegrationTestBase {

    private long createTicket(Session reporter, String category, String severity, String scope) throws Exception {
        MvcResult result = mockMvc.perform(withJson(post("/api/incidents"), Map.of(
                        "title", "Team can't log in to the CRM",
                        "description", "Everyone in sales sees access denied since this morning.",
                        "categoryId", categoryId(category, reporter),
                        "severity", severity,
                        "impactScope", scope))
                        .header("Authorization", reporter.bearer()))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andReturn();
        Number id = read(result, "$.id");
        return id.longValue();
    }

    private Map<String, Object> statusChange(String status, String reason, String note) {
        Map<String, Object> body = new HashMap<>();
        body.put("status", status);
        body.put("reason", reason);
        body.put("resolutionNote", note);
        return body;
    }

    @Test
    void fullLifecycleFromSubmissionToClosure() throws Exception {
        Session employee = registerEmployee();
        Session agent = registerAgent();

        // 1. Employee submits: the engine classifies it (brief example: multiple people locked out -> HIGH)
        long id = createTicket(employee, "Account Access", "BLOCKING", "MY_TEAM");
        mockMvc.perform(get("/api/incidents/" + id).header("Authorization", employee.bearer()))
                .andExpect(jsonPath("$.priority").value("HIGH"))
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.classificationRule").doesNotExist()) // staff-only
                .andExpect(jsonPath("$.allowedTransitions", hasSize(0)));

        // 2. Agent starts work: auto-assigned
        mockMvc.perform(withJson(patch("/api/incidents/" + id + "/status"), statusChange("IN_PROGRESS", null, null))
                        .header("Authorization", agent.bearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.assignee.id").value((int) agent.userId()))
                .andExpect(jsonPath("$.classificationRule").value("ACCESS_MULTI"));

        // 3. Agent writes one public comment and one internal note
        mockMvc.perform(withJson(post("/api/incidents/" + id + "/comments"),
                        Map.of("body", "Looking into the directory group now.", "internal", false))
                        .header("Authorization", agent.bearer()))
                .andExpect(status().isCreated());
        mockMvc.perform(withJson(post("/api/incidents/" + id + "/comments"),
                        Map.of("body", "Weekend clean-up script removed the Sales group.", "internal", true))
                        .header("Authorization", agent.bearer()))
                .andExpect(status().isCreated());

        // 4. The employee only ever receives the public comment
        mockMvc.perform(get("/api/incidents/" + id + "/comments").header("Authorization", employee.bearer()))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[*].internal", everyItem(is(false))));
        mockMvc.perform(get("/api/incidents/" + id + "/comments").header("Authorization", agent.bearer()))
                .andExpect(jsonPath("$", hasSize(2)));

        // 5. Resolving needs a note
        mockMvc.perform(withJson(patch("/api/incidents/" + id + "/status"), statusChange("RESOLVED", null, null))
                        .header("Authorization", agent.bearer()))
                .andExpect(status().isBadRequest());
        mockMvc.perform(withJson(patch("/api/incidents/" + id + "/status"),
                        statusChange("RESOLVED", null, "Restored the Sales-CRM group."))
                        .header("Authorization", agent.bearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resolvedAt").exists());

        // 6. Employee now sees "confirm" and "reopen" options, and confirms
        mockMvc.perform(get("/api/incidents/" + id).header("Authorization", employee.bearer()))
                .andExpect(jsonPath("$.allowedTransitions", hasItem("CLOSED")))
                .andExpect(jsonPath("$.allowedTransitions", hasItem("IN_PROGRESS")));
        mockMvc.perform(withJson(patch("/api/incidents/" + id + "/status"), statusChange("CLOSED", null, null))
                        .header("Authorization", employee.bearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CLOSED"))
                .andExpect(jsonPath("$.permissions.canComment").value(false));

        // 7. Audit trail recorded every step
        MvcResult history = mockMvc.perform(get("/api/incidents/" + id + "/history").header("Authorization", agent.bearer()))
                .andExpect(status().isOk())
                .andReturn();
        List<String> events = read(history, "$[*].eventType");
        org.assertj.core.api.Assertions.assertThat(events).containsExactly(
                "CREATED", "ASSIGNMENT_CHANGED", "STATUS_CHANGED", "RESOLUTION_ADDED", "STATUS_CHANGED", "STATUS_CHANGED");
    }

    @Test
    void employeesOnlySeeTheirOwnTickets() throws Exception {
        Session alice = registerEmployee();
        Session bob = registerEmployee();
        long alicesTicket = createTicket(alice, "Hardware", "MINOR", "JUST_ME");

        mockMvc.perform(get("/api/incidents/" + alicesTicket).header("Authorization", bob.bearer()))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/incidents/" + alicesTicket + "/comments").header("Authorization", bob.bearer()))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/incidents").header("Authorization", bob.bearer()))
                .andExpect(jsonPath("$.content[*].id", not(hasItem((int) alicesTicket))));
        mockMvc.perform(get("/api/incidents").header("Authorization", alice.bearer()))
                .andExpect(jsonPath("$.content[*].id", hasItem((int) alicesTicket)));
    }

    @Test
    void employeesCannotWriteInternalNotesOrChangePriority() throws Exception {
        Session employee = registerEmployee();
        long id = createTicket(employee, "Software", "MAJOR", "JUST_ME");

        mockMvc.perform(withJson(post("/api/incidents/" + id + "/comments"), Map.of("body", "secret", "internal", true))
                        .header("Authorization", employee.bearer()))
                .andExpect(status().isForbidden());
        mockMvc.perform(withJson(patch("/api/incidents/" + id + "/priority"), Map.of("priority", "CRITICAL", "reason", "urgent"))
                        .header("Authorization", employee.bearer()))
                .andExpect(status().isForbidden());
    }

    @Test
    void illegalTransitionsAreRejectedWithConflict() throws Exception {
        Session employee = registerEmployee();
        Session agent = registerAgent();
        long id = createTicket(employee, "Network", "MAJOR", "JUST_ME");

        mockMvc.perform(withJson(patch("/api/incidents/" + id + "/status"), statusChange("RESOLVED", null, "note"))
                        .header("Authorization", agent.bearer()))
                .andExpect(status().isConflict());
    }

    @Test
    void priorityOverrideIsHiddenFromTheEmployeesHistory() throws Exception {
        Session employee = registerEmployee();
        Session agent = registerAgent();
        long id = createTicket(employee, "Hardware", "MINOR", "JUST_ME");

        mockMvc.perform(withJson(patch("/api/incidents/" + id + "/priority"), Map.of("priority", "HIGH", "reason", "Exec laptop"))
                        .header("Authorization", agent.bearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.prioritySource").value("MANUAL"))
                .andExpect(jsonPath("$.enginePriority").value("LOW"));

        mockMvc.perform(get("/api/incidents/" + id + "/history").header("Authorization", employee.bearer()))
                .andExpect(jsonPath("$[*].eventType", not(hasItem("PRIORITY_CHANGED"))));
        mockMvc.perform(get("/api/incidents/" + id + "/history").header("Authorization", agent.bearer()))
                .andExpect(jsonPath("$[*].eventType", hasItem("PRIORITY_CHANGED")));
    }

    @Test
    void adminReportsReflectTickets() throws Exception {
        Session employee = registerEmployee();
        createTicket(employee, "System Outage", "BLOCKING", "WHOLE_COMPANY");
        Session admin = admin();

        mockMvc.perform(get("/api/reports/summary").header("Authorization", admin.bearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalIncidents", greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.criticalIncidents", greaterThanOrEqualTo(1)));
        mockMvc.perform(get("/api/reports/by-priority").header("Authorization", admin.bearer()))
                .andExpect(jsonPath("$", hasSize(4)));
        mockMvc.perform(get("/api/reports/trends?interval=week").header("Authorization", admin.bearer()))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/reports/trends?interval=month").header("Authorization", admin.bearer()))
                .andExpect(status().isBadRequest());
    }
}
