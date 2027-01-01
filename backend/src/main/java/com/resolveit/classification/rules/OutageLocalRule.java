package com.resolveit.classification.rules;

import com.resolveit.category.CategoryKind;
import com.resolveit.classification.IncidentFacts;
import com.resolveit.incident.Priority;

/** A system outage with narrower reach (one person or one team): HIGH. */
public class OutageLocalRule extends ConditionRule {

    public OutageLocalRule() {
        super("OUTAGE_LOCAL", Priority.HIGH);
    }

    @Override
    protected boolean matches(IncidentFacts f) {
        return f.categoryKind() == CategoryKind.SYSTEM_OUTAGE;
    }
}
