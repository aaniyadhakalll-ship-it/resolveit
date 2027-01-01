package com.resolveit.classification.rules;

import com.resolveit.category.CategoryKind;
import com.resolveit.classification.IncidentFacts;
import com.resolveit.incident.Priority;

/** Any other security incident: HIGH. Security is never left at medium or low. */
public class SecurityAnyRule extends ConditionRule {

    public SecurityAnyRule() {
        super("SECURITY_ANY", Priority.HIGH);
    }

    @Override
    protected boolean matches(IncidentFacts f) {
        return f.categoryKind() == CategoryKind.SECURITY;
    }
}
