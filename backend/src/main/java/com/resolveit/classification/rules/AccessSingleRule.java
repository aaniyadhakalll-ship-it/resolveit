package com.resolveit.classification.rules;

import com.resolveit.category.CategoryKind;
import com.resolveit.classification.IncidentFacts;
import com.resolveit.incident.Priority;

/** One person's login problem: MEDIUM. */
public class AccessSingleRule extends ConditionRule {

    public AccessSingleRule() {
        super("ACCESS_SINGLE", Priority.MEDIUM);
    }

    @Override
    protected boolean matches(IncidentFacts f) {
        return f.categoryKind() == CategoryKind.ACCOUNT_ACCESS;
    }
}
