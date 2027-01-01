# How the code works: a guided tour for beginners

This guide explains the Java and Spring ideas in ResolveIT by pointing at the real code.
Read it with the project open in IntelliJ, and jump to each file as it comes up.

**Suggested reading order:** `Incident.java` → `PriorityRule.java` + `rules/` →
`IncidentService.java` → `IncidentController.java` → `SecurityConfig.java` → the tests.

---

## 1. Classes and objects: `Incident.java`

A **class** is a blueprint. An **object** is one thing built from it.
`Incident` is the blueprint for "a ticket"; ticket #42 is one object.

```java
public class Incident {
    private String title;              // each ticket has its own title
    private IncidentStatus status;     // ...and its own status

    public void moveTo(IncidentStatus newStatus, Instant now) { ... }  // something a ticket can do
}
```

**`private`** means only code inside `Incident` can change `status` directly. Everyone else must
call `moveTo(...)`, which also keeps `resolvedAt` and `closedAt` correct. This is
**encapsulation**: the object protects its own data so it can never be half-updated.
That's why there's no `setStatus()` method.

**`enum`** (`IncidentStatus`, `Priority`...) is a type with a fixed list of values. The compiler
won't let you write `Priority.URGENT` because it doesn't exist, so typos are caught before the
program even runs.

## 2. Interfaces: `PriorityRule.java`

An **interface** is a promise: "anything that is a `PriorityRule` has an `id()` and an
`evaluate(facts)` method." It doesn't say *how*.

```java
public interface PriorityRule {
    String id();
    Optional<Priority> evaluate(IncidentFacts facts);
}
```

`PriorityClassifier` only ever talks to `PriorityRule`s. It loops through them and asks each
one. It has no idea which concrete rule it's talking to, and it doesn't need to know. So:

- To add a rule, write one new class. The classifier doesn't change.
- To test a rule, create it and call `evaluate` with some facts.

This is the **Strategy pattern**, and it demonstrates the **open/closed principle**: open for
extension (new rules), closed for modification (existing code untouched).

`Optional<Priority>` is Java's way of saying "maybe a value, maybe nothing." A rule returns
`Optional.empty()` to mean "this isn't my case, ask the next rule."

## 3. Abstract classes and inheritance: `rules/ConditionRule.java`

Most rules have the same shape: *if (condition) then (fixed priority)*. Instead of repeating
that in nine classes, `ConditionRule` holds the shared part and leaves one method blank:

```java
abstract class ConditionRule implements PriorityRule {
    protected abstract boolean matches(IncidentFacts facts);   // each rule fills this in

    public final Optional<Priority> evaluate(IncidentFacts facts) {
        return matches(facts) ? Optional.of(result) : Optional.empty();
    }
}

public class AccessMultiRule extends ConditionRule {           // "extends" = inherits
    protected boolean matches(IncidentFacts f) {
        return f.categoryKind() == ACCOUNT_ACCESS && f.impactScope().affectsMoreThanOnePerson();
    }
}
```

**`abstract`** means "can't be created directly; it's a half-finished blueprint."
**`extends`** means `AccessMultiRule` *is a* `ConditionRule` and gets its code for free.
**`final`** on `evaluate` stops subclasses from changing the shared logic by accident.

## 4. Annotations: the `@` labels

An **annotation** is a label that tells a tool how to treat the code below it. You'll see:

| Annotation | Plain meaning |
|---|---|
| `@Entity` | "This class is a database table" |
| `@Service` / `@RestController` / `@Component` | "Spring, create one of these and manage it for me" |
| `@GetMapping("/{id}")` | "Call this method for GET requests to this URL" |
| `@Valid`, `@NotBlank`, `@Size(max = 120)` | "Check these rules on the incoming data; reply 400 if broken" |
| `@Transactional` | "Run this whole method as one database transaction" |
| `@PreAuthorize("hasRole('ADMIN')")` | "Only admins may call this" |
| `@Test` | "JUnit, this method is a test" |

Annotations do nothing by themselves. Spring, Hibernate and JUnit read them and act.

## 5. Dependency injection: `IncidentService`'s constructor

`IncidentService` needs a repository, the classifier, the audit service and a clock. It
**never creates them itself**. It just asks for them in its constructor:

```java
public IncidentService(IncidentRepository incidentRepository,
                       PriorityClassifier classifier,
                       AuditService auditService,
                       Clock clock, ...) {
    this.incidentRepository = incidentRepository;
    ...
}
```

At startup Spring sees this constructor, finds (or builds) each of those objects, and passes
them in. That's **dependency injection**: dependencies are *injected* from outside instead of
created inside with `new`.

Why it matters, in one example: in `IncidentServiceTest` we pass in **fake** repositories
(Mockito mocks) and a **frozen clock**. The service can't tell the difference, so we can test
its rules without a database and with exact, predictable times. If the service had written
`new IncidentRepository()` inside itself, that would be impossible.

The objects Spring manages are called **beans**. A method marked `@Bean` (see
`ClassificationConfig` and `TimeConfig`) is how you tell Spring to manage an object you build yourself.

## 6. The three layers: follow one request

**"Priya submits a ticket."** Open these files side by side:

1. **`IncidentController.create(...)`** (the waiter). Receives `POST /api/incidents`. Spring
   converts the JSON into a `CreateIncidentRequest` and checks `@Valid`. The controller asks
   `CurrentUserService` who's calling, then hands over to the service. No business rules here.
2. **`IncidentService.create(...)`** (the chef). Loads the category (rejects inactive ones),
   asks the classifier for a priority, builds the `Incident`, saves it, records the audit entry,
   and returns a DTO. All of this is inside one `@Transactional` method, so it's all-or-nothing.
3. **`IncidentRepository`** (the pantry). `save(...)` writes the row. We never wrote that code:
   Spring Data generates it from the interface.

The controller never touches the database; the repository never makes decisions. Each layer
can be changed or tested without the others.

## 7. Repositories: code you never write

```java
public interface IncidentCommentRepository extends JpaRepository<IncidentComment, Long> {
    List<IncidentComment> findByIncidentIdAndInternalFalseOrderByCreatedAtAscIdAsc(Long incidentId);
}
```

Spring Data reads the method **name** and generates the SQL:
`WHERE incident_id = ? AND internal = false ORDER BY created_at, id`. This exact method is how
employees never receive internal notes: the query itself leaves them out.

`IncidentHistoryRepository` is interesting for what it leaves out: it extends the bare
`Repository` interface and declares only `save` and `find`. So there is **no delete method
anywhere** for audit history. That's how "immutable history" is enforced in code.

## 8. JPA relationships: `@ManyToOne`

```java
@ManyToOne(fetch = FetchType.LAZY, optional = false)
@JoinColumn(name = "reporter_id")
private User reporter;
```

"Many incidents → one reporter." In the database that's a `reporter_id` column (a foreign key).
In Java, it's just a `User` field. Hibernate translates between the two.

**`LAZY`** means "don't load the user until someone actually uses it." For lists, we *do* want
them, so the repository uses `@EntityGraph(attributePaths = {"category", "reporter", "assignee"})`
to load everything in **one** query. Without it, 20 tickets could trigger 60 extra queries
(the "N+1 problem", a classic interview topic).

We deliberately did **not** add `@OneToMany List<IncidentComment> comments` on `Incident`.
Comments are loaded by their own repository when needed, which keeps the model simple and
avoids accidentally loading thousands of rows.

## 9. DTOs and records: what leaves the server

`Incident` (the entity) holds everything. `IncidentDetailResponse` (a DTO) holds only what the
API should send, and for employees, the staff-only fields are `null` (and dropped from JSON).

DTOs are Java **records**: compact, unchangeable data holders.

```java
public record ChangePriorityRequest(@NotNull Priority priority, @NotBlank String reason) { }
```

That one line gives you a constructor, getters (`priority()`, `reason()`), `equals` and `toString`.

## 10. Security: how a request proves who it's from

1. **Login** (`AuthService.login`): checks the password against the BCrypt hash, then
   `JwtService` creates a signed token containing the user id and role.
2. **Every request** carries `Authorization: Bearer <token>`. `SecurityConfig` tells Spring to
   verify the signature and expiry before any controller runs. A bad token → 401.
3. **URL rules** in `SecurityConfig`: `/api/admin/**` needs `ROLE_ADMIN`.
4. **Service rules**: `IncidentService` checks "is this your ticket?", "are you staff?" using the
   user loaded **fresh from the database** (`CurrentUserService`). So a deactivated user is
   locked out instantly, even though their token hasn't expired.

## 11. Errors: `GlobalExceptionHandler`

Services throw meaningful exceptions (`NotFoundException`, `ConflictException`...).
`@RestControllerAdvice` catches them everywhere and turns each into the right HTTP status plus
the standard JSON error. Services stay clean: they say *what* went wrong, not *how to send it over HTTP*.

## 12. Tests: see `05-testing.md`

Start with `PriorityClassifierTest` (simplest), then `IncidentServiceTest` (Mockito), then
`IncidentWorkflowIntegrationTest` (the whole system).

---

## Check yourself

Try answering these in your own words; they're common interview questions:

1. Why does `IncidentService` receive its dependencies in the constructor instead of creating them?
2. What would you change to add a rule "anything mentioning 'CEO' is High"? (One new class +
   one line in `application.yml`.)
3. How does the system guarantee an employee never sees an internal note, even if the frontend has a bug?
4. What happens if two agents change the same ticket at the same moment? (Look for `@Version`.)
5. Why is there no `setStatus()` on `Incident`?
