package com.resolveit.classification;

import com.resolveit.classification.rules.DefaultRules;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Tells Spring how to build the one shared {@link PriorityClassifier}.
 *
 * <p>A method marked {@code @Bean} returns an object that Spring keeps and injects wherever it's
 * needed (e.g. into IncidentService's constructor). We build it by hand here, rather than
 * marking every rule {@code @Component}, so the exact same construction is used in unit tests.
 */
@Configuration
public class ClassificationConfig {

    private static final Logger log = LoggerFactory.getLogger(ClassificationConfig.class);

    @Bean
    public PriorityClassifier priorityClassifier(ClassificationProperties properties) {
        PriorityClassifier classifier = new PriorityClassifier(
                DefaultRules.all(properties.routineKeywords()), properties.ruleOrder());
        log.info("Priority classifier active rules (in order): {}", classifier.activeRuleIds());
        return classifier;
    }
}
