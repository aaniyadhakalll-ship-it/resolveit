package com.resolveit.incident;

import com.resolveit.common.exception.ConflictException;
import com.resolveit.common.exception.ForbiddenException;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static com.resolveit.incident.IncidentStatus.CLOSED;
import static com.resolveit.incident.IncidentStatus.IN_PROGRESS;
import static com.resolveit.incident.IncidentStatus.OPEN;
import static com.resolveit.incident.IncidentStatus.PENDING;
import static com.resolveit.incident.IncidentStatus.RESOLVED;

/**
 * The ticket lifecycle rules from requirements section 4, in one testable class.
 *
 * <p>The rules are data (a table of "from → to: who may do it, what's required"), not a tangle
 * of if-statements. Adding a transition means adding one line in the constructor.
 */
@Component
public class StatusTransitionPolicy {

    /**
     * What one allowed move requires.
     *
     * @param staffMayDo             agents and admins may make this move
     * @param reporterMayDo          the employee who reported the ticket may make this move
     * @param reasonRequired         the request must include a reason
     * @param resolutionNoteRequired the request must include a resolution note
     */
    public record TransitionRule(boolean staffMayDo, boolean reporterMayDo,
                                 boolean reasonRequired, boolean resolutionNoteRequired) {
    }

    private final Map<IncidentStatus, Map<IncidentStatus, TransitionRule>> rules = new EnumMap<>(IncidentStatus.class);

    public StatusTransitionPolicy() {
        //      from         to            staff  reporter reason  note
        allow(OPEN,        IN_PROGRESS, rule(true,  false,  false,  false));
        allow(IN_PROGRESS, PENDING,     rule(true,  false,  true,   false));
        allow(PENDING,     IN_PROGRESS, rule(true,  false,  false,  false));
        allow(IN_PROGRESS, RESOLVED,    rule(true,  false,  false,  true));
        allow(RESOLVED,    CLOSED,      rule(true,  true,   false,  false));
        allow(RESOLVED,    IN_PROGRESS, rule(true,  true,   true,   false)); // reopen
        allow(OPEN,        CLOSED,      rule(true,  false,  true,   false)); // duplicate / invalid
    }

    private static TransitionRule rule(boolean staff, boolean reporter, boolean reason, boolean note) {
        return new TransitionRule(staff, reporter, reason, note);
    }

    private void allow(IncidentStatus from, IncidentStatus to, TransitionRule rule) {
        rules.computeIfAbsent(from, k -> new EnumMap<>(IncidentStatus.class)).put(to, rule);
    }

    public Optional<TransitionRule> find(IncidentStatus from, IncidentStatus to) {
        return Optional.ofNullable(rules.getOrDefault(from, Collections.emptyMap()).get(to));
    }

    /**
     * Checks a requested move and returns what it requires.
     *
     * @throws ConflictException  if the move isn't part of the lifecycle at all (409)
     * @throws ForbiddenException if the move exists but this person may not make it (403)
     */
    public TransitionRule check(IncidentStatus from, IncidentStatus to, boolean isStaff, boolean isReporter) {
        if (from == to) {
            throw new ConflictException("The ticket is already " + label(to));
        }
        TransitionRule rule = find(from, to).orElseThrow(() -> new ConflictException(
                "A ticket can't move from " + label(from) + " to " + label(to)));
        if (!permits(rule, isStaff, isReporter)) {
            throw new ForbiddenException(
                    "You are not allowed to move this ticket from " + label(from) + " to " + label(to));
        }
        return rule;
    }

    /** The statuses this person could move the ticket to right now (drives the UI buttons). */
    public List<IncidentStatus> allowedTargets(IncidentStatus from, boolean isStaff, boolean isReporter) {
        List<IncidentStatus> targets = new ArrayList<>();
        rules.getOrDefault(from, Collections.emptyMap()).forEach((to, rule) -> {
            if (permits(rule, isStaff, isReporter)) {
                targets.add(to);
            }
        });
        return targets;
    }

    private static boolean permits(TransitionRule rule, boolean isStaff, boolean isReporter) {
        return (isStaff && rule.staffMayDo()) || (isReporter && rule.reporterMayDo());
    }

    private static String label(IncidentStatus status) {
        return status.name().replace('_', ' ');
    }
}
