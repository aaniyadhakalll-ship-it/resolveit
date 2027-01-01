package com.resolveit.classification.rules;

import com.resolveit.classification.IncidentFacts;
import com.resolveit.incident.ImpactScope;
import com.resolveit.incident.Priority;

/** Anything affecting the whole company, in any category: HIGH. */
public class CompanyWideRule extends ConditionRule {

    public CompanyWideRule() {
        super("COMPANY_WIDE", Priority.HIGH);
    }

    @Override
    protected boolean matches(IncidentFacts f) {
        return f.impactScope() == ImpactScope.WHOLE_COMPANY;
    }
}
