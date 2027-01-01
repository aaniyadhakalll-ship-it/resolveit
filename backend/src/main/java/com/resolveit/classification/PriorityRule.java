package com.resolveit.classification;

import com.resolveit.incident.Priority;

import java.util.Optional;

/**
 * One classification rule.
 *
 * <p>This is a Java <b>interface</b>: a promise that any class implementing it will have these two
 * methods. The classifier only knows about {@code PriorityRule}; it doesn't care which concrete
 * rule it is talking to. So adding a rule means writing one new class, and no existing code
 * changes. (This is the "Strategy" design pattern, and the "open/closed principle".)
 */
public interface PriorityRule {

    /** Stable id stored on the ticket, e.g. "ACCESS_MULTI". */
    String id();

    /**
     * @return the priority if this rule applies to the facts, or {@code Optional.empty()} if it
     *         doesn't ("not my decision, ask the next rule").
     */
    Optional<Priority> evaluate(IncidentFacts facts);
}
