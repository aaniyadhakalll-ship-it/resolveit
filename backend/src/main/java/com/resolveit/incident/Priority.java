package com.resolveit.incident;

/**
 * How urgently IT should work on a ticket.
 *
 * <p>Each value carries a numeric rank (1 = most urgent). The rank is also stored in the
 * database so "sort by priority" puts CRITICAL first; sorting the text alphabetically would give
 * CRITICAL, HIGH, LOW, MEDIUM.
 */
public enum Priority {
    CRITICAL(1),
    HIGH(2),
    MEDIUM(3),
    LOW(4);

    private final short rank;

    Priority(int rank) {
        this.rank = (short) rank;
    }

    public short rank() {
        return rank;
    }
}
