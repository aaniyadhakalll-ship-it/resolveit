package com.resolveit.classification.rules;

import com.resolveit.classification.IncidentFacts;
import com.resolveit.classification.PriorityRule;
import com.resolveit.incident.Priority;

import java.util.Optional;

/**
 * Shared base for rules shaped like "if [condition], then [fixed priority]".
 *
 * <p>An <b>abstract class</b> is a half-finished class: it holds the code every rule shares
 * ({@code id()} and {@code evaluate()}) and leaves one method, {@code matches}, for each
 * subclass to fill in. This is <b>inheritance</b>: each rule "is a" ConditionRule.
 */
abstract class ConditionRule implements PriorityRule {

    private final String id;
    private final Priority result;

    protected ConditionRule(String id, Priority result) {
        this.id = id;
        this.result = result;
    }

    /** The one thing each rule decides for itself: does it apply to these facts? */
    protected abstract boolean matches(IncidentFacts facts);

    @Override
    public final String id() {
        return id;
    }

    @Override
    public final Optional<Priority> evaluate(IncidentFacts facts) {
        return matches(facts) ? Optional.of(result) : Optional.empty();
    }
}
