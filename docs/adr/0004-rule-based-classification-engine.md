# ADR 0004: Priority classification as a separate rule engine

**Status:** Accepted (implemented in Stage 7) · **Stage:** 1

## Context
New tickets need a suggested priority. The brief requires the logic to be separate from ticket management, configurable, testable, and not AI-based.

## Options considered
1. **One big `if/else` block** inside `IncidentService`.
2. **A separate engine made of small rule objects** (the *Strategy* and *Chain of Responsibility* design patterns).

## Decision
Option 2.

```java
// The idea, not final code
public interface PriorityRule {
    String id();                                   // e.g. "ACCESS_MULTI"
    Optional<Priority> evaluate(IncidentFacts facts); // empty = "doesn't apply"
}

public class PriorityClassifier {
    private final List<PriorityRule> rules;        // in priority order, from config
    public Classification classify(IncidentFacts facts) {
        // first rule that returns a value wins; otherwise default rule
    }
}
```

## Why
- **Open/closed principle:** a new rule is a new class. Existing rules aren't touched, so they can't be broken by the change.
- **Testable in isolation:** `IncidentFacts` is a plain object (category, severity, scope, text). Tests need no database or Spring, and each rule gets its own small test.
- **Explainable:** the result carries the ID of the rule that fired, which is stored on the ticket and shown to agents.
- **Configurable:** rule order and keyword lists live in `application.yml`.

## Consequences
- `IncidentService` depends on the classifier, but the classifier knows nothing about incidents being saved. Dependencies point one way only.
- If AI classification is ever added, it can be one more `PriorityRule` implementation, or a separate "suggestion" shown alongside.
