package com.resolveit;

import com.resolveit.category.CategoryKind;
import com.resolveit.category.IncidentCategory;
import com.resolveit.incident.ImpactScope;
import com.resolveit.incident.Incident;
import com.resolveit.incident.Priority;
import com.resolveit.incident.Severity;
import com.resolveit.user.Role;
import com.resolveit.user.User;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;

/**
 * Builders for test objects. In real use, the database assigns ids; in unit tests there's no
 * database, so we set the private {@code id} field directly with ReflectionTestUtils.
 */
public final class TestData {

    private TestData() {
    }

    public static User user(long id, Role role) {
        User user = new User(role.name().toLowerCase() + id + "@test.resolveit", "Test " + role + " " + id,
                "not-a-real-hash", role, Instant.EPOCH);
        ReflectionTestUtils.setField(user, "id", id);
        return user;
    }

    public static IncidentCategory category(long id, String name, CategoryKind kind) {
        IncidentCategory category = new IncidentCategory(name, null, kind, Instant.EPOCH);
        ReflectionTestUtils.setField(category, "id", id);
        return category;
    }

    public static Incident incident(long id, User reporter, IncidentCategory category) {
        Incident incident = new Incident("Laptop won't start", "It shows a black screen after the logo.",
                category, Severity.MAJOR, ImpactScope.JUST_ME, reporter, Priority.MEDIUM, "DEFAULT", Instant.EPOCH);
        ReflectionTestUtils.setField(incident, "id", id);
        return incident;
    }
}
