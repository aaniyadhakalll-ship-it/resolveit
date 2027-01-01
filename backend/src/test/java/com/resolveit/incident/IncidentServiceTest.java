package com.resolveit.incident;

import com.resolveit.TestData;
import com.resolveit.audit.AuditService;
import com.resolveit.audit.HistoryEventType;
import com.resolveit.category.CategoryKind;
import com.resolveit.category.IncidentCategory;
import com.resolveit.category.IncidentCategoryRepository;
import com.resolveit.classification.PriorityClassifier;
import com.resolveit.classification.rules.DefaultRules;
import com.resolveit.common.exception.BadRequestException;
import com.resolveit.common.exception.ForbiddenException;
import com.resolveit.common.exception.NotFoundException;
import com.resolveit.incident.dto.AssignRequest;
import com.resolveit.incident.dto.ChangePriorityRequest;
import com.resolveit.incident.dto.ChangeStatusRequest;
import com.resolveit.incident.dto.CreateIncidentRequest;
import com.resolveit.incident.dto.IncidentDetailResponse;
import com.resolveit.user.Role;
import com.resolveit.user.User;
import com.resolveit.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Unit tests for IncidentService using Mockito.
 *
 * <p>{@code @Mock} creates fake repositories: they return whatever we tell them to
 * ({@code when(...).thenReturn(...)}) and record how they were called ({@code verify(...)}).
 * So we test the service's <em>rules</em> without a database. The classifier and transition
 * policy are real objects, since they're pure logic with no dependencies.
 */
@ExtendWith(MockitoExtension.class)
class IncidentServiceTest {

    private static final Instant NOW = Instant.parse("2027-01-10T15:00:00Z");

    @Mock
    private IncidentRepository incidentRepository;
    @Mock
    private IncidentCategoryRepository categoryRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private AuditService auditService;

    private IncidentService service;

    private final User employee = TestData.user(1L, Role.EMPLOYEE);
    private final User otherEmployee = TestData.user(2L, Role.EMPLOYEE);
    private final User agent = TestData.user(3L, Role.AGENT);
    private final IncidentCategory accountAccess = TestData.category(4L, "Account Access", CategoryKind.ACCOUNT_ACCESS);

    @BeforeEach
    void setUp() {
        PriorityClassifier classifier = new PriorityClassifier(DefaultRules.all(List.of("install")),
                DefaultRules.defaultOrder());
        service = new IncidentService(incidentRepository, categoryRepository, userRepository, classifier,
                new StatusTransitionPolicy(), auditService, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private Incident existingTicketOf(User reporter) {
        Incident incident = TestData.incident(10L, reporter, accountAccess);
        when(incidentRepository.findWithDetailsById(10L)).thenReturn(Optional.of(incident));
        return incident;
    }

    // ---------------------------------------------------------------- create

    @Test
    void createClassifiesTheTicketAndRecordsHistory() {
        when(categoryRepository.findById(4L)).thenReturn(Optional.of(accountAccess));
        when(incidentRepository.save(any(Incident.class))).thenAnswer(call -> {
            Incident saved = call.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", 42L);
            return saved;
        });

        IncidentDetailResponse result = service.create(new CreateIncidentRequest(
                "Team can't log in to the CRM", "All of sales sees access denied since this morning.",
                4L, Severity.BLOCKING, ImpactScope.MY_TEAM), employee);

        assertThat(result.id()).isEqualTo(42L);
        assertThat(result.status()).isEqualTo(IncidentStatus.OPEN);
        assertThat(result.priority()).isEqualTo(Priority.HIGH);       // ACCESS_MULTI rule
        assertThat(result.createdAt()).isEqualTo(NOW);
        assertThat(result.classificationRule()).isNull();             // staff-only field hidden from employees
        assertThat(result.allowedTransitions()).isEmpty();            // employees can't start work
        verify(auditService).record(any(Incident.class), eq(employee), eq(HistoryEventType.CREATED),
                eq("priority"), isNull(), eq("HIGH"), contains("ACCESS_MULTI"), eq(false));
    }

    @Test
    void createRejectsAnInactiveCategory() {
        accountAccess.setActive(false);
        when(categoryRepository.findById(4L)).thenReturn(Optional.of(accountAccess));

        assertThatThrownBy(() -> service.create(new CreateIncidentRequest(
                "Locked out", "Account locked after password change", 4L, Severity.MAJOR, ImpactScope.JUST_ME), employee))
                .isInstanceOf(BadRequestException.class);
        verify(incidentRepository, never()).save(any());
    }

    // ---------------------------------------------------------------- visibility

    @Test
    void employeeCannotSeeSomeoneElsesTicket() {
        existingTicketOf(otherEmployee);
        assertThatThrownBy(() -> service.get(10L, employee)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void staffCanSeeAnyTicketAndGetStaffOnlyFields() {
        existingTicketOf(otherEmployee);
        IncidentDetailResponse result = service.get(10L, agent);
        assertThat(result.classificationRule()).isEqualTo("DEFAULT");
        assertThat(result.permissions().canAddInternalNote()).isTrue();
        assertThat(result.allowedTransitions()).containsExactlyInAnyOrder(IncidentStatus.IN_PROGRESS, IncidentStatus.CLOSED);
    }

    // ---------------------------------------------------------------- status

    @Test
    void startingWorkOnAnUnassignedTicketAssignsTheAgent() {
        Incident incident = existingTicketOf(employee);

        service.changeStatus(10L, new ChangeStatusRequest(IncidentStatus.IN_PROGRESS, null, null), agent);

        assertThat(incident.getStatus()).isEqualTo(IncidentStatus.IN_PROGRESS);
        assertThat(incident.isAssignedTo(agent)).isTrue();
        verify(auditService).record(any(Incident.class), eq(agent), eq(HistoryEventType.ASSIGNMENT_CHANGED),
                eq("assignee"), isNull(), eq(agent.getFullName()), any(), eq(false));
    }

    @Test
    void resolvingWithoutANoteIsRejectedAndNothingIsRecorded() {
        Incident incident = existingTicketOf(employee);
        incident.moveTo(IncidentStatus.IN_PROGRESS, NOW);

        assertThatThrownBy(() -> service.changeStatus(10L,
                new ChangeStatusRequest(IncidentStatus.RESOLVED, null, "   "), agent))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("resolution note");
        assertThat(incident.getStatus()).isEqualTo(IncidentStatus.IN_PROGRESS);
        verifyNoInteractions(auditService);
    }

    @Test
    void resolvingWithANoteSetsResolvedTime() {
        Incident incident = existingTicketOf(employee);
        incident.moveTo(IncidentStatus.IN_PROGRESS, Instant.EPOCH);

        service.changeStatus(10L, new ChangeStatusRequest(IncidentStatus.RESOLVED, null,
                "Reset the password and cleared cached credentials."), agent);

        assertThat(incident.getStatus()).isEqualTo(IncidentStatus.RESOLVED);
        assertThat(incident.getResolvedAt()).isEqualTo(NOW);
        assertThat(incident.getResolutionNote()).startsWith("Reset the password");
    }

    @Test
    void reporterMustGiveAReasonToReopen() {
        Incident incident = existingTicketOf(employee);
        incident.moveTo(IncidentStatus.IN_PROGRESS, Instant.EPOCH);
        incident.recordResolutionNote("Fixed", Instant.EPOCH);
        incident.moveTo(IncidentStatus.RESOLVED, Instant.EPOCH);

        assertThatThrownBy(() -> service.changeStatus(10L,
                new ChangeStatusRequest(IncidentStatus.IN_PROGRESS, "", null), employee))
                .isInstanceOf(BadRequestException.class);

        service.changeStatus(10L, new ChangeStatusRequest(IncidentStatus.IN_PROGRESS, "Still broken", null), employee);
        assertThat(incident.getStatus()).isEqualTo(IncidentStatus.IN_PROGRESS);
        assertThat(incident.getResolvedAt()).isNull(); // no longer resolved
    }

    // ---------------------------------------------------------------- priority & assignment

    @Test
    void employeesCannotChangePriority() {
        assertThatThrownBy(() -> service.changePriority(10L,
                new ChangePriorityRequest(Priority.CRITICAL, "It's urgent to me"), employee))
                .isInstanceOf(ForbiddenException.class);
        verifyNoInteractions(incidentRepository, auditService);
    }

    @Test
    void manualPriorityChangeIsRecordedAsInternal() {
        Incident incident = existingTicketOf(employee);

        service.changePriority(10L, new ChangePriorityRequest(Priority.HIGH, "VIP affected"), agent);

        assertThat(incident.getPriority()).isEqualTo(Priority.HIGH);
        assertThat(incident.getPrioritySource()).isEqualTo(PrioritySource.MANUAL);
        assertThat(incident.getEnginePriority()).isEqualTo(Priority.MEDIUM); // original suggestion kept
        verify(auditService).record(any(Incident.class), eq(agent), eq(HistoryEventType.PRIORITY_CHANGED),
                eq("priority"), eq("MEDIUM"), eq("HIGH"), eq("VIP affected"), eq(true));
    }

    @Test
    void ticketsCanOnlyBeAssignedToStaff() {
        existingTicketOf(employee);
        when(userRepository.findById(2L)).thenReturn(Optional.of(otherEmployee));

        assertThatThrownBy(() -> service.assign(10L, new AssignRequest(2L), agent))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("agents or admins");
    }

    @Test
    void agentCanAssignAndUnassign() {
        Incident incident = existingTicketOf(employee);
        when(userRepository.findById(3L)).thenReturn(Optional.of(agent));

        service.assign(10L, new AssignRequest(3L), agent);
        assertThat(incident.isAssignedTo(agent)).isTrue();

        service.assign(10L, new AssignRequest(null), agent);
        assertThat(incident.getAssignee()).isNull();
    }
}
