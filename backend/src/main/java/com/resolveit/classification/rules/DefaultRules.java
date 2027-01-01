package com.resolveit.classification.rules;

import com.resolveit.classification.PriorityRule;

import java.util.List;

/**
 * Builds the full set of built-in rules. Configuration then chooses which of them run, and in
 * what order. Used by both the Spring configuration and the unit tests.
 */
public final class DefaultRules {

    private DefaultRules() {
    }

    public static List<PriorityRule> all(List<String> routineKeywords) {
        return List.of(
                new OutageWideRule(),
                new SecuritySevereRule(),
                new SecurityAnyRule(),
                new OutageLocalRule(),
                new AccessMultiRule(),
                new CompanyWideRule(),
                new RoutineRequestRule(routineKeywords),
                new AccessSingleRule(),
                new BlockingIndividualRule());
    }

    /** The default evaluation order (mirrors application.yml). */
    public static List<String> defaultOrder() {
        return List.of("OUTAGE_WIDE", "SECURITY_SEVERE", "SECURITY_ANY", "OUTAGE_LOCAL", "ACCESS_MULTI",
                "COMPANY_WIDE", "ROUTINE_REQUEST", "ACCESS_SINGLE", "BLOCKING_INDIVIDUAL");
    }
}
