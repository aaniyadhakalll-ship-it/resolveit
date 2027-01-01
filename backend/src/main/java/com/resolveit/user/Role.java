package com.resolveit.user;

/** The three kinds of user. Stored in the database as text ("EMPLOYEE", ...). */
public enum Role {
    EMPLOYEE,
    AGENT,
    ADMIN;

    /** Agents and admins are "IT staff": they can see and work on every ticket. */
    public boolean isStaff() {
        return this == AGENT || this == ADMIN;
    }
}
