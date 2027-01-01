package com.resolveit.classification;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

/**
 * Settings for the classification engine, read from the {@code resolveit.classification} section
 * of application.yml. Changing rule order or keywords needs no code change (FR-62).
 */
@ConfigurationProperties(prefix = "resolveit.classification")
public record ClassificationProperties(List<String> ruleOrder, List<String> routineKeywords) {

    public ClassificationProperties {
        ruleOrder = ruleOrder == null ? List.of() : List.copyOf(ruleOrder);
        routineKeywords = routineKeywords == null ? List.of() : List.copyOf(routineKeywords);
    }
}
