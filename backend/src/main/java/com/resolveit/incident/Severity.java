package com.resolveit.incident;

/** How badly the problem blocks the person who reported it (their own view, FR-12). */
public enum Severity {
    /** Annoying, but I can still work. */
    MINOR,
    /** I can only do part of my work. */
    MAJOR,
    /** I can't work at all. */
    BLOCKING
}
