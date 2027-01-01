package com.resolveit.classification.rules;

import com.resolveit.category.CategoryKind;
import com.resolveit.classification.IncidentFacts;
import com.resolveit.incident.ImpactScope;
import com.resolveit.incident.Priority;

/** A system outage hitting several teams or the whole company: CRITICAL. */
public class OutageWideRule extends ConditionRule {

    public OutageWideRule() {
        super("OUTAGE_WIDE", Priority.CRITICAL);
    }

    @Override
    protected boolean matches(IncidentFacts f) {
        return f.categoryKind() == CategoryKind.SYSTEM_OUTAGE
                && f.impactScope().isAtLeast(ImpactScope.MULTIPLE_TEAMS);
    }
}
