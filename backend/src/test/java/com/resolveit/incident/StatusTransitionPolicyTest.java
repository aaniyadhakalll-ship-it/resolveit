package com.resolveit.incident;

import com.resolveit.common.exception.ConflictException;
import com.resolveit.common.exception.ForbiddenException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import static com.resolveit.incident.IncidentStatus.CLOSED;
import static com.resolveit.incident.IncidentStatus.IN_PROGRESS;
import static com.resolveit.incident.IncidentStatus.OPEN;
import static com.resolveit.incident.IncidentStatus.PENDING;
import static com.resolveit.incident.IncidentStatus.RESOLVED;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class StatusTransitionPolicyTest {

    private static final boolean STAFF = true;
    private static final boolean NOT_STAFF = false;
    private static final boolean REPORTER = true;
    private static final boolean NOT_REPORTER = false;

    private final StatusTransitionPolicy policy = new StatusTransitionPolicy();

    @Test
    void staffCanStartWorkOnAnOpenTicket() {
        var rule = policy.check(OPEN, IN_PROGRESS, STAFF, NOT_REPORTER);
        assertThat(rule.reasonRequired()).isFalse();
    }

    @Test
    void reporterCannotStartWork() {
        assertThatThrownBy(() -> policy.check(OPEN, IN_PROGRESS, NOT_STAFF, REPORTER))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void resolvingRequiresAResolutionNote() {
        assertThat(policy.check(IN_PROGRESS, RESOLVED, STAFF, NOT_REPORTER).resolutionNoteRequired()).isTrue();
    }

    @Test
    void puttingOnHoldRequiresAReason() {
        assertThat(policy.check(IN_PROGRESS, PENDING, STAFF, NOT_REPORTER).reasonRequired()).isTrue();
    }

    @Test
    void reporterCanConfirmOrReopenTheirResolvedTicket() {
        assertThat(policy.check(RESOLVED, CLOSED, NOT_STAFF, REPORTER).reasonRequired()).isFalse();
        assertThat(policy.check(RESOLVED, IN_PROGRESS, NOT_STAFF, REPORTER).reasonRequired()).isTrue();
    }

    @Test
    void anotherEmployeeCannotCloseSomeoneElsesTicket() {
        assertThatThrownBy(() -> policy.check(RESOLVED, CLOSED, NOT_STAFF, NOT_REPORTER))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void closingAsDuplicateRequiresReasonAndStaff() {
        assertThat(policy.check(OPEN, CLOSED, STAFF, NOT_REPORTER).reasonRequired()).isTrue();
        assertThatThrownBy(() -> policy.check(OPEN, CLOSED, NOT_STAFF, REPORTER))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void movingToTheSameStatusIsAConflict() {
        assertThatThrownBy(() -> policy.check(OPEN, OPEN, STAFF, NOT_REPORTER))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("already");
    }

    @Test
    void closedIsFinal() {
        assertThat(policy.allowedTargets(CLOSED, STAFF, REPORTER)).isEmpty();
    }

    @Test
    void allowedTargetsDependOnWhoIsAsking() {
        assertThat(policy.allowedTargets(OPEN, STAFF, NOT_REPORTER)).containsExactlyInAnyOrder(IN_PROGRESS, CLOSED);
        assertThat(policy.allowedTargets(OPEN, NOT_STAFF, REPORTER)).isEmpty();
        assertThat(policy.allowedTargets(RESOLVED, NOT_STAFF, REPORTER)).containsExactlyInAnyOrder(IN_PROGRESS, CLOSED);
    }

    /** Every (from, to) pair that is NOT in the lifecycle table must be rejected with 409. */
    @ParameterizedTest(name = "{0} -> {1} is not allowed")
    @MethodSource("illegalTransitions")
    void illegalTransitionsAreConflicts(IncidentStatus from, IncidentStatus to) {
        assertThatThrownBy(() -> policy.check(from, to, STAFF, REPORTER))
                .isInstanceOf(ConflictException.class);
    }

    static Stream<Arguments> illegalTransitions() {
        Set<String> legal = Set.of(
                "OPEN>IN_PROGRESS", "IN_PROGRESS>PENDING", "PENDING>IN_PROGRESS", "IN_PROGRESS>RESOLVED",
                "RESOLVED>CLOSED", "RESOLVED>IN_PROGRESS", "OPEN>CLOSED");
        List<Arguments> illegal = new ArrayList<>();
        for (IncidentStatus from : IncidentStatus.values()) {
            for (IncidentStatus to : IncidentStatus.values()) {
                if (!legal.contains(from + ">" + to)) {
                    illegal.add(Arguments.of(from, to));
                }
            }
        }
        return illegal.stream();
    }
}
