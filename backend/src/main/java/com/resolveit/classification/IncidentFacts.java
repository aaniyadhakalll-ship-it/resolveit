package com.resolveit.classification;

import com.resolveit.category.CategoryKind;
import com.resolveit.incident.ImpactScope;
import com.resolveit.incident.Severity;

import java.util.Locale;
import java.util.Objects;

/**
 * Everything the classification engine is allowed to look at, in one plain object.
 *
 * <p>Because this is a simple {@code record} (no database, no Spring), tests can create one in a
 * single line: {@code new IncidentFacts(SECURITY, BLOCKING, JUST_ME, "Phishing", "...")}.
 */
public record IncidentFacts(CategoryKind categoryKind,
                            Severity severity,
                            ImpactScope impactScope,
                            String title,
                            String description) {

    public IncidentFacts {
        Objects.requireNonNull(categoryKind, "categoryKind");
        Objects.requireNonNull(severity, "severity");
        Objects.requireNonNull(impactScope, "impactScope");
        title = title == null ? "" : title;
        description = description == null ? "" : description;
    }

    /** Title + description in lower case, for keyword matching. */
    public String searchableText() {
        return (title + " " + description).toLowerCase(Locale.ROOT);
    }
}
