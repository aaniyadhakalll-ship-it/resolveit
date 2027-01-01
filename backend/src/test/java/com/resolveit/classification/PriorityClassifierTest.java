package com.resolveit.classification;

import com.resolveit.category.CategoryKind;
import com.resolveit.classification.rules.DefaultRules;
import com.resolveit.incident.ImpactScope;
import com.resolveit.incident.Severity;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.List;

import static com.resolveit.category.CategoryKind.ACCOUNT_ACCESS;
import static com.resolveit.category.CategoryKind.HARDWARE;
import static com.resolveit.category.CategoryKind.NETWORK;
import static com.resolveit.category.CategoryKind.SECURITY;
import static com.resolveit.category.CategoryKind.SOFTWARE;
import static com.resolveit.category.CategoryKind.SYSTEM_OUTAGE;
import static com.resolveit.incident.ImpactScope.JUST_ME;
import static com.resolveit.incident.ImpactScope.MULTIPLE_TEAMS;
import static com.resolveit.incident.ImpactScope.MY_TEAM;
import static com.resolveit.incident.ImpactScope.WHOLE_COMPANY;
import static com.resolveit.incident.Priority.CRITICAL;
import static com.resolveit.incident.Priority.HIGH;
import static com.resolveit.incident.Priority.LOW;
import static com.resolveit.incident.Priority.MEDIUM;
import static com.resolveit.incident.Severity.BLOCKING;
import static com.resolveit.incident.Severity.MAJOR;
import static com.resolveit.incident.Severity.MINOR;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Unit tests for the classification engine. No Spring, no database: plain objects in, result out.
 * That's why these run in milliseconds.
 */
class PriorityClassifierTest {

    private static final List<String> KEYWORDS = List.of("install", "request", "licence", "license", "upgrade");

    private final PriorityClassifier classifier =
            new PriorityClassifier(DefaultRules.all(KEYWORDS), DefaultRules.defaultOrder());

    private Classification classify(CategoryKind kind, Severity severity, ImpactScope scope, String title) {
        return classifier.classify(new IncidentFacts(kind, severity, scope, title, "Details provided by the employee."));
    }

    @Nested
    @DisplayName("Examples from the project brief")
    class BriefExamples {

        @Test
        void completeSystemOutageIsCritical() {
            Classification result = classify(SYSTEM_OUTAGE, BLOCKING, WHOLE_COMPANY, "Email is down for everyone");
            assertThat(result.priority()).isEqualTo(CRITICAL);
            assertThat(result.ruleId()).isEqualTo("OUTAGE_WIDE");
        }

        @Test
        void severeSecurityIncidentIsCritical() {
            Classification result = classify(SECURITY, BLOCKING, JUST_ME, "Ransomware message on my screen");
            assertThat(result.priority()).isEqualTo(CRITICAL);
            assertThat(result.ruleId()).isEqualTo("SECURITY_SEVERE");
        }

        @Test
        void minorSecurityIncidentIsStillHigh() {
            Classification result = classify(SECURITY, MINOR, JUST_ME, "Got a phishing email");
            assertThat(result.priority()).isEqualTo(HIGH);
            assertThat(result.ruleId()).isEqualTo("SECURITY_ANY");
        }

        @Test
        void multipleEmployeesUnableToLogInIsHigh() {
            Classification result = classify(ACCOUNT_ACCESS, BLOCKING, MY_TEAM, "Team can't log in to CRM");
            assertThat(result.priority()).isEqualTo(HIGH);
            assertThat(result.ruleId()).isEqualTo("ACCESS_MULTI");
        }

        @Test
        void individualLoginIssueIsMedium() {
            Classification result = classify(ACCOUNT_ACCESS, BLOCKING, JUST_ME, "Locked out of my account");
            assertThat(result.priority()).isEqualTo(MEDIUM);
            assertThat(result.ruleId()).isEqualTo("ACCESS_SINGLE");
        }

        @Test
        void routineSoftwareInstallationIsLow() {
            Classification result = classify(SOFTWARE, MINOR, JUST_ME, "Please install Zoom");
            assertThat(result.priority()).isEqualTo(LOW);
            assertThat(result.ruleId()).isEqualTo("ROUTINE_REQUEST");
        }
    }

    @ParameterizedTest(name = "security with scope {0} is never below HIGH")
    @EnumSource(ImpactScope.class)
    void securityIsNeverBelowHigh(ImpactScope scope) {
        for (Severity severity : Severity.values()) {
            assertThat(classify(SECURITY, severity, scope, "Suspicious activity").priority())
                    .isIn(CRITICAL, HIGH);
        }
    }

    @Test
    void outageAffectingOnePersonIsHigh() {
        Classification result = classify(SYSTEM_OUTAGE, MAJOR, JUST_ME, "Payroll site won't load for me");
        assertThat(result.priority()).isEqualTo(HIGH);
        assertThat(result.ruleId()).isEqualTo("OUTAGE_LOCAL");
    }

    @Test
    void anythingCompanyWideIsHigh() {
        Classification result = classify(NETWORK, MINOR, WHOLE_COMPANY, "Internet slow everywhere");
        assertThat(result.priority()).isEqualTo(HIGH);
        assertThat(result.ruleId()).isEqualTo("COMPANY_WIDE");
    }

    @Test
    void routineKeywordsOnlyLowerMinorSoftwareTickets() {
        // Same keyword, but the person is blocked: should NOT be treated as routine.
        Classification result = classify(SOFTWARE, BLOCKING, JUST_ME, "Install keeps failing, can't work");
        assertThat(result.priority()).isEqualTo(MEDIUM);
        assertThat(result.ruleId()).isEqualTo("BLOCKING_INDIVIDUAL");
    }

    @Test
    void keywordMatchingIgnoresCase() {
        assertThat(classify(SOFTWARE, MINOR, JUST_ME, "LICENSE UPGRADE for Figma").priority()).isEqualTo(LOW);
    }

    @Test
    void fallsBackToLowForMinorProblems() {
        Classification result = classify(HARDWARE, MINOR, JUST_ME, "Monitor flickers sometimes");
        assertThat(result.priority()).isEqualTo(LOW);
        assertThat(result.ruleId()).isEqualTo(PriorityClassifier.DEFAULT_RULE_ID);
    }

    @Test
    void fallsBackToMediumOtherwise() {
        Classification result = classify(NETWORK, MAJOR, MULTIPLE_TEAMS, "Meeting room Wi-Fi drops");
        assertThat(result.priority()).isEqualTo(MEDIUM);
        assertThat(result.ruleId()).isEqualTo(PriorityClassifier.DEFAULT_RULE_ID);
    }

    @Nested
    @DisplayName("Configuration")
    class Configuration {

        @Test
        void ruleOrderComesFromConfiguration() {
            // Put ACCESS_SINGLE first: now even a team-wide login problem is only MEDIUM.
            var reordered = new PriorityClassifier(DefaultRules.all(KEYWORDS), List.of("ACCESS_SINGLE", "ACCESS_MULTI"));
            var result = reordered.classify(new IncidentFacts(ACCOUNT_ACCESS, BLOCKING, MY_TEAM, "t", "d"));
            assertThat(result.ruleId()).isEqualTo("ACCESS_SINGLE");
            assertThat(result.priority()).isEqualTo(MEDIUM);
        }

        @Test
        void rulesLeftOutOfConfigurationAreSwitchedOff() {
            var withoutSecurity = new PriorityClassifier(DefaultRules.all(KEYWORDS), List.of("OUTAGE_WIDE"));
            var result = withoutSecurity.classify(new IncidentFacts(SECURITY, MINOR, JUST_ME, "t", "d"));
            assertThat(result.ruleId()).isEqualTo(PriorityClassifier.DEFAULT_RULE_ID);
        }

        @Test
        void unknownRuleIdStopsStartup() {
            assertThatThrownBy(() -> new PriorityClassifier(DefaultRules.all(KEYWORDS), List.of("TYPO_RULE")))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("TYPO_RULE");
        }

        @Test
        void customKeywordsAreUsed() {
            var custom = new PriorityClassifier(DefaultRules.all(List.of("font")), List.of("ROUTINE_REQUEST"));
            var result = custom.classify(new IncidentFacts(SOFTWARE, MINOR, JUST_ME, "Need a new font", "d"));
            assertThat(result.priority()).isEqualTo(LOW);
        }
    }
}
