package com.resolveit.classification.rules;

import com.resolveit.category.CategoryKind;
import com.resolveit.classification.IncidentFacts;
import com.resolveit.incident.Priority;
import com.resolveit.incident.Severity;

import java.util.List;
import java.util.Locale;

/**
 * A minor software request like "please install Zoom": LOW.
 * The keyword list comes from configuration, so IT can tune it without a code change.
 */
public class RoutineRequestRule extends ConditionRule {

    private final List<String> keywords;

    public RoutineRequestRule(List<String> keywords) {
        super("ROUTINE_REQUEST", Priority.LOW);
        this.keywords = keywords.stream()
                .map(k -> k.trim().toLowerCase(Locale.ROOT))
                .filter(k -> !k.isEmpty())
                .toList();
    }

    @Override
    protected boolean matches(IncidentFacts f) {
        if (f.categoryKind() != CategoryKind.SOFTWARE || f.severity() != Severity.MINOR) {
            return false;
        }
        String text = f.searchableText();
        return keywords.stream().anyMatch(text::contains);
    }
}
