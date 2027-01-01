package com.resolveit.classification;

import com.resolveit.incident.Priority;
import com.resolveit.incident.Severity;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Suggests a priority for a new ticket by asking each rule in order; the first rule that answers
 * wins (the "chain of responsibility" pattern). If no rule answers, a default applies.
 *
 * <p>This class knows nothing about databases, HTTP or Spring. It takes facts and returns a
 * result, which makes it trivial to unit-test (see {@code PriorityClassifierTest}).
 */
public class PriorityClassifier {

    public static final String DEFAULT_RULE_ID = "DEFAULT";

    private final List<PriorityRule> orderedRules;

    /**
     * @param availableRules every rule the engine knows about
     * @param ruleOrder      which rules to use, in order (from configuration). Rules not listed are
     *                       switched off. An unknown id stops the app from starting, so a typo in
     *                       application.yml is caught immediately instead of silently ignored.
     */
    public PriorityClassifier(Collection<PriorityRule> availableRules, List<String> ruleOrder) {
        Map<String, PriorityRule> byId = new LinkedHashMap<>();
        for (PriorityRule rule : availableRules) {
            if (byId.put(rule.id(), rule) != null) {
                throw new IllegalArgumentException("Duplicate classification rule id: " + rule.id());
            }
        }
        List<PriorityRule> ordered = new ArrayList<>();
        for (String id : ruleOrder) {
            PriorityRule rule = byId.get(id);
            if (rule == null) {
                throw new IllegalArgumentException(
                        "Unknown classification rule '" + id + "'. Known rules: " + byId.keySet());
            }
            ordered.add(rule);
        }
        this.orderedRules = List.copyOf(ordered);
    }

    public Classification classify(IncidentFacts facts) {
        for (PriorityRule rule : orderedRules) {
            Optional<Priority> result = rule.evaluate(facts);
            if (result.isPresent()) {
                return new Classification(result.get(), rule.id());
            }
        }
        // Nothing matched: minor problems are LOW, everything else MEDIUM.
        Priority fallback = facts.severity() == Severity.MINOR ? Priority.LOW : Priority.MEDIUM;
        return new Classification(fallback, DEFAULT_RULE_ID);
    }

    /** The active rule ids, in evaluation order (useful for logging and tests). */
    public List<String> activeRuleIds() {
        return orderedRules.stream().map(PriorityRule::id).toList();
    }
}
