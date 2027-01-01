package com.resolveit.bootstrap;

import com.resolveit.audit.AuditService;
import com.resolveit.audit.HistoryEventType;
import com.resolveit.category.IncidentCategory;
import com.resolveit.category.IncidentCategoryRepository;
import com.resolveit.classification.Classification;
import com.resolveit.classification.IncidentFacts;
import com.resolveit.classification.PriorityClassifier;
import com.resolveit.comment.IncidentComment;
import com.resolveit.comment.IncidentCommentRepository;
import com.resolveit.incident.ImpactScope;
import com.resolveit.incident.Incident;
import com.resolveit.incident.IncidentRepository;
import com.resolveit.incident.IncidentStatus;
import com.resolveit.incident.Priority;
import com.resolveit.incident.Severity;
import com.resolveit.user.Role;
import com.resolveit.user.User;
import com.resolveit.user.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.resolveit.incident.ImpactScope.JUST_ME;
import static com.resolveit.incident.ImpactScope.MULTIPLE_TEAMS;
import static com.resolveit.incident.ImpactScope.MY_TEAM;
import static com.resolveit.incident.ImpactScope.WHOLE_COMPANY;
import static com.resolveit.incident.IncidentStatus.CLOSED;
import static com.resolveit.incident.IncidentStatus.IN_PROGRESS;
import static com.resolveit.incident.IncidentStatus.OPEN;
import static com.resolveit.incident.IncidentStatus.PENDING;
import static com.resolveit.incident.IncidentStatus.RESOLVED;
import static com.resolveit.incident.Severity.BLOCKING;
import static com.resolveit.incident.Severity.MAJOR;
import static com.resolveit.incident.Severity.MINOR;

/**
 * Fills an <b>empty</b> database with realistic demo users and tickets, so the dashboards have
 * something to show. Only runs when DEMO_DATA_ENABLED=true, and never in production.
 *
 * <p>Demo accounts all use the domain {@value #DEMO_DOMAIN} and share the password from
 * DEMO_PASSWORD, so demo data is clearly separated from real users. The password is never
 * written in the code.
 *
 * <p>Tickets go through the real classifier, and every step writes real audit history, so
 * the demo behaves exactly like live data. Timestamps are spread over the last 30 days.
 */
@Component
@Order(2)
public class DemoDataSeeder implements ApplicationRunner {

    static final String DEMO_DOMAIN = "demo.resolveit.dev";
    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);

    private final DemoDataProperties properties;
    private final UserRepository userRepository;
    private final IncidentCategoryRepository categoryRepository;
    private final IncidentRepository incidentRepository;
    private final IncidentCommentRepository commentRepository;
    private final PriorityClassifier classifier;
    private final AuditService auditService;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    public DemoDataSeeder(DemoDataProperties properties, UserRepository userRepository,
                          IncidentCategoryRepository categoryRepository, IncidentRepository incidentRepository,
                          IncidentCommentRepository commentRepository, PriorityClassifier classifier,
                          AuditService auditService, PasswordEncoder passwordEncoder, Clock clock) {
        this.properties = properties;
        this.userRepository = userRepository;
        this.categoryRepository = categoryRepository;
        this.incidentRepository = incidentRepository;
        this.commentRepository = commentRepository;
        this.classifier = classifier;
        this.auditService = auditService;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
    }

    /** What one demo ticket looks like and how far through its lifecycle it gets. */
    private record Template(String title, String description, String category, Severity severity, ImpactScope scope,
                            int reporter, Integer agent, Duration age, IncidentStatus finalStatus,
                            Duration resolveAfter, String resolutionNote, String pendingReason,
                            Priority overrideTo, boolean duplicate, List<Note> notes) {
    }

    /** A comment on a demo ticket. author: "R" = reporter, "A" = assigned agent. */
    private record Note(String author, String body, boolean internal) {
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!properties.enabled()) {
            return;
        }
        if (properties.password() == null || properties.password().length() < 8) {
            log.warn("DEMO_DATA_ENABLED is true but DEMO_PASSWORD is missing or shorter than 8 characters; skipping demo data.");
            return;
        }
        if (incidentRepository.count() > 0 || userRepository.existsByEmail("priya@" + DEMO_DOMAIN)) {
            log.info("Database already has data; demo seeding skipped.");
            return;
        }

        Instant now = Instant.now(clock);
        String hash = passwordEncoder.encode(properties.password());
        List<User> employees = List.of(
                demoUser("priya", "Priya Sharma", Role.EMPLOYEE, hash, now),
                demoUser("marcus", "Marcus Chen", Role.EMPLOYEE, hash, now),
                demoUser("sofia", "Sofia Rossi", Role.EMPLOYEE, hash, now));
        List<User> agents = List.of(
                demoUser("jordan", "Jordan Lee", Role.AGENT, hash, now),
                demoUser("amara", "Amara Okafor", Role.AGENT, hash, now));
        demoUser("admin", "Demo Admin", Role.ADMIN, hash, now);

        Map<String, IncidentCategory> categories = categoryRepository.findAll().stream()
                .collect(Collectors.toMap(IncidentCategory::getName, Function.identity()));

        for (Template t : templates()) {
            seedTicket(t, employees, agents, categories, now);
        }
        log.info("Demo data created: 6 users (password from DEMO_PASSWORD, emails @{}) and {} tickets.",
                DEMO_DOMAIN, templates().size());
    }

    private User demoUser(String handle, String name, Role role, String hash, Instant now) {
        return userRepository.save(new User(handle + "@" + DEMO_DOMAIN, name, hash, role, now.minus(Duration.ofDays(45))));
    }

    private void seedTicket(Template t, List<User> employees, List<User> agents,
                            Map<String, IncidentCategory> categories, Instant now) {
        IncidentCategory category = categories.get(t.category());
        if (category == null) {
            return; // an admin renamed a default category; skip rather than fail startup
        }
        User reporter = employees.get(t.reporter());
        User agent = t.agent() == null ? null : agents.get(t.agent());

        Instant createdAt = now.minus(t.age());
        Classification c = classifier.classify(
                new IncidentFacts(category.getKind(), t.severity(), t.scope(), t.title(), t.description()));
        Incident incident = incidentRepository.save(new Incident(t.title(), t.description(), category,
                t.severity(), t.scope(), reporter, c.priority(), c.ruleId(), createdAt));
        auditService.record(incident, reporter, HistoryEventType.CREATED, "priority", null, c.priority().name(),
                "Priority suggested by rule " + c.ruleId(), false, createdAt);

        if (t.duplicate()) {
            User closer = agents.get(0);
            Instant at = createdAt.plus(Duration.ofMinutes(30));
            move(incident, closer, OPEN, CLOSED, "Duplicate of an existing outage ticket", at);
            return;
        }
        if (t.finalStatus() == OPEN || agent == null) {
            addNotes(t, incident, reporter, agent, createdAt.plus(Duration.ofMinutes(10)));
            return;
        }

        Instant started = createdAt.plus(Duration.ofMinutes(20));
        incident.assignTo(agent, started);
        auditService.record(incident, agent, HistoryEventType.ASSIGNMENT_CHANGED, "assignee", null,
                agent.getFullName(), "Assigned automatically when work started", false, started);
        move(incident, agent, OPEN, IN_PROGRESS, null, started);

        if (t.overrideTo() != null) {
            Instant at = started.plus(Duration.ofMinutes(5));
            Priority old = incident.getPriority();
            incident.changePriorityManually(t.overrideTo(), at);
            auditService.record(incident, agent, HistoryEventType.PRIORITY_CHANGED, "priority", old.name(),
                    t.overrideTo().name(), "Affects the executive team's calendars ahead of board meeting", true, at);
        }

        addNotes(t, incident, reporter, agent, started.plus(Duration.ofMinutes(15)));

        if (t.finalStatus() == PENDING) {
            move(incident, agent, IN_PROGRESS, PENDING, t.pendingReason(), started.plus(Duration.ofMinutes(40)));
            return;
        }
        if (t.finalStatus() == IN_PROGRESS) {
            return;
        }

        Instant resolvedAt = createdAt.plus(t.resolveAfter());
        incident.recordResolutionNote(t.resolutionNote(), resolvedAt);
        auditService.record(incident, agent, HistoryEventType.RESOLUTION_ADDED, "resolutionNote", null,
                t.resolutionNote(), null, false, resolvedAt);
        move(incident, agent, IN_PROGRESS, RESOLVED, null, resolvedAt);

        if (t.finalStatus() == CLOSED) {
            Instant closedAt = resolvedAt.plus(Duration.ofHours(20));
            if (closedAt.isAfter(now)) {
                closedAt = now.minus(Duration.ofMinutes(5));
            }
            move(incident, reporter, RESOLVED, CLOSED, null, closedAt);
        }
    }

    private void move(Incident incident, User actor, IncidentStatus from, IncidentStatus to, String reason, Instant at) {
        incident.moveTo(to, at);
        auditService.record(incident, actor, HistoryEventType.STATUS_CHANGED, "status", from.name(), to.name(),
                reason, false, at);
    }

    private void addNotes(Template t, Incident incident, User reporter, User agent, Instant start) {
        Instant at = start;
        for (Note note : t.notes()) {
            User author = "A".equals(note.author()) && agent != null ? agent : reporter;
            commentRepository.save(new IncidentComment(incident, author, note.body(), note.internal(), at));
            at = at.plus(Duration.ofMinutes(7));
        }
    }

    private static Duration days(long d) {
        return Duration.ofDays(d);
    }

    private static Duration hours(long h) {
        return Duration.ofHours(h);
    }

    private static List<Template> templates() {
        return List.of(
                new Template("VPN keeps disconnecting for the finance team",
                        "Since this morning the VPN drops every 10-15 minutes for everyone on the finance team. We lose access to the accounting system each time.",
                        "Network", MAJOR, MY_TEAM, 0, 0, hours(26), IN_PROGRESS, null, null, null, null, false,
                        List.of(new Note("A", "Thanks Priya. Can you tell me which VPN server you're connecting to (shown in the client)?", false),
                                new Note("R", "It says ca-east-2.", false),
                                new Note("A", "ca-east-2 shows packet loss on the monitoring dashboard. Escalating to network vendor.", true))),
                new Template("Company email is down for everyone",
                        "Nobody can send or receive email. Outlook says it can't connect to the server. Web mail is also failing.",
                        "System Outage", BLOCKING, WHOLE_COMPANY, 1, 1, days(12), CLOSED, hours(3),
                        "Mail server certificate had expired. Renewed the certificate and restarted the mail service; monitoring added for future expiry.",
                        null, null, false, List.of()),
                new Template("Duplicate: email not working",
                        "I can't get any email at all, is it just me?",
                        "System Outage", MAJOR, JUST_ME, 2, null, days(12), CLOSED, null, null, null, null, true, List.of()),
                new Template("Suspicious email asking for payroll login",
                        "Got an email that looks like it's from HR asking me to confirm my payroll login on an unfamiliar website. I haven't clicked anything.",
                        "Security", MAJOR, JUST_ME, 1, 1, days(5), RESOLVED, hours(2),
                        "Confirmed phishing. Sender blocked company-wide, message purged from all mailboxes, no credentials were entered.",
                        null, null, false,
                        List.of(new Note("A", "Thanks for reporting instead of clicking. This is exactly the right move.", false))),
                new Template("Can't log in to the HR portal",
                        "The HR portal says my account is locked after I changed my password yesterday.",
                        "Account Access", BLOCKING, JUST_ME, 2, 0, days(2), PENDING, null, null,
                        "Waiting for employee to confirm phone number for MFA reset", null, false,
                        List.of(new Note("A", "I can reset your MFA. Can you confirm the last 3 digits of the phone number on your account?", false),
                                new Note("A", "Policy: MFA reset needs identity check before unlock.", true))),
                new Template("Whole sales team locked out of the CRM",
                        "All 8 people on the sales team get 'access denied' when opening the CRM since the weekend.",
                        "Account Access", BLOCKING, MY_TEAM, 0, 1, days(8), CLOSED, hours(5),
                        "A group permission was removed during a weekend directory clean-up. Restored the Sales-CRM group and added a change-review step.",
                        null, null, false, List.of()),
                new Template("Please install Adobe Acrobat",
                        "I need Adobe Acrobat installed to edit contract PDFs. Not urgent.",
                        "Software", MINOR, JUST_ME, 1, null, days(3), OPEN, null, null, null, null, false, List.of()),
                new Template("Laptop battery is swelling",
                        "The bottom of my laptop is bulging and the trackpad is raised. It still turns on.",
                        "Hardware", MAJOR, JUST_ME, 2, 0, days(6), RESOLVED, hours(6),
                        "Battery swelling is a fire risk. Laptop taken out of service and replaced with a loaner; data migrated.",
                        null, null, false, List.of()),
                new Template("Printer on floor 3 keeps jamming",
                        "The big printer near the kitchen on floor 3 jams every few pages.",
                        "Hardware", MINOR, MY_TEAM, 0, null, hours(4), OPEN, null, null, null, null, false, List.of()),
                new Template("Possible malware on the shared drive",
                        "Several files on the shared project drive were renamed with a strange extension and won't open. Two teams have noticed.",
                        "Security", BLOCKING, MULTIPLE_TEAMS, 1, 1, hours(2), IN_PROGRESS, null, null, null, null, false,
                        List.of(new Note("A", "Isolated file server FS-02 from the network. Restoring from last night's backup once scan completes.", true),
                                new Note("A", "Please don't open files on the shared drive until we confirm it's safe.", false))),
                new Template("Wi-Fi is slow in the meeting rooms",
                        "Video calls keep freezing in the 4th floor meeting rooms. Other areas seem fine.",
                        "Network", MINOR, MULTIPLE_TEAMS, 2, 0, days(15), CLOSED, days(2),
                        "Access point in room 4B was on an overloaded channel. Reconfigured channels and added a second access point.",
                        null, null, false, List.of()),
                new Template("Excel crashes when opening large files",
                        "Excel closes without warning whenever I open our quarterly model (about 80 MB).",
                        "Software", MAJOR, JUST_ME, 0, 0, days(9), CLOSED, hours(20),
                        "Installed the 64-bit version of Office and increased memory limits; file now opens normally.",
                        null, null, false, List.of()),
                new Template("Request licence upgrade for Figma",
                        "Could I get my Figma licence upgraded to the professional plan for the new design project?",
                        "Software", MINOR, JUST_ME, 2, 1, days(20), CLOSED, days(1),
                        "Licence upgraded to professional after manager approval.",
                        null, null, false, List.of()),
                new Template("Payroll system unavailable",
                        "The payroll system shows a 503 error for the whole finance and HR departments. Payroll run is due tomorrow.",
                        "System Outage", BLOCKING, MULTIPLE_TEAMS, 0, 0, days(25), CLOSED, hours(2),
                        "Database disk was full. Cleared old logs, expanded the disk and added a disk-space alert.",
                        null, null, false, List.of()),
                new Template("Second monitor flickering",
                        "My second monitor flickers every few minutes. Annoying but I can still work.",
                        "Hardware", MINOR, JUST_ME, 1, null, hours(30), OPEN, null, null, null, null, false, List.of()),
                new Template("Shared calendar not syncing",
                        "The leadership team's shared calendar stopped syncing to our phones. New meetings don't show up.",
                        "Software", MAJOR, MY_TEAM, 2, 0, days(4), IN_PROGRESS, null, null, null, Priority.HIGH, false,
                        List.of(new Note("A", "Raised to High: the board meeting is Thursday.", true))),
                new Template("New hire needs accounts set up",
                        "Our new analyst starts Monday and needs email, Slack and CRM accounts.",
                        "Account Access", MINOR, JUST_ME, 0, 1, days(18), CLOSED, hours(8),
                        "All three accounts created and credentials sent to the manager through the secure channel.",
                        null, null, false, List.of()),
                new Template("Company website is down",
                        "Our public website returns an error page. Customers are emailing about it.",
                        "System Outage", BLOCKING, WHOLE_COMPANY, 1, 0, days(28), CLOSED, hours(1),
                        "Hosting provider outage in one region. Failed over to the backup region; provider confirmed root cause.",
                        null, null, false, List.of()));
    }
}
