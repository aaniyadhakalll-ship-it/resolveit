package com.resolveit.classification.rules;

import com.resolveit.category.CategoryKind;
import com.resolveit.classification.IncidentFacts;
import com.resolveit.incident.Priority;
import com.resolveit.incident.Severity;

/** A security incident that is blocking someone or affects more than one person: CRITICAL. */
public class SecuritySevereRule extends ConditionRule {

    public SecuritySevereRule() {
        super("SECURITY_SEVERE", Priority.CRITICAL);
    }

    @Override
    protected boolean matches(IncidentFacts f) {
        return f.categoryKind() == CategoryKind.SECURITY
                && (f.severity() == Severity.BLOCKING || f.impactScope().affectsMoreThanOnePerson());
    }
}
