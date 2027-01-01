package com.resolveit.classification;

import com.resolveit.incident.Priority;

/** The engine's answer: a priority, plus the id of the rule that produced it (FR-64). */
public record Classification(Priority priority, String ruleId) {
}
