package com.resolveit.incident;

/** How many people the problem affects (FR-13). Declared from narrowest to widest. */
public enum ImpactScope {
    JUST_ME,
    MY_TEAM,
    MULTIPLE_TEAMS,
    WHOLE_COMPANY;

    /** True for every scope wider than a single person. */
    public boolean affectsMoreThanOnePerson() {
        return this != JUST_ME;
    }

    /** Compare scopes using their declaration order: JUST_ME &lt; MY_TEAM &lt; ... */
    public boolean isAtLeast(ImpactScope other) {
        return this.ordinal() >= other.ordinal();
    }
}
