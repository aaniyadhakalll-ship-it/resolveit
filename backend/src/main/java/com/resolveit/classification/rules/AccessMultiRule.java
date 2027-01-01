package com.resolveit.classification.rules;

import com.resolveit.category.CategoryKind;
import com.resolveit.classification.IncidentFacts;
import com.resolveit.incident.Priority;

/** Several people can't log in: HIGH. */
public class AccessMultiRule extends ConditionRule {

    public AccessMultiRule() {
        super("ACCESS_MULTI", Priority.HIGH);
    }

    @Override
    protected boolean matches(IncidentFacts f) {
        return f.categoryKind() == CategoryKind.ACCOUNT_ACCESS && f.impactScope().affectsMoreThanOnePerson();
    }
}
