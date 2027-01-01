package com.resolveit.classification.rules;

import com.resolveit.classification.IncidentFacts;
import com.resolveit.incident.Priority;
import com.resolveit.incident.Severity;

/** Someone can't work at all, but it isn't covered by a more specific rule: MEDIUM. */
public class BlockingIndividualRule extends ConditionRule {

    public BlockingIndividualRule() {
        super("BLOCKING_INDIVIDUAL", Priority.MEDIUM);
    }

    @Override
    protected boolean matches(IncidentFacts f) {
        return f.severity() == Severity.BLOCKING;
    }
}
