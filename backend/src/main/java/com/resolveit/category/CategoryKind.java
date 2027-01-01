package com.resolveit.category;

/**
 * The stable "type" of a category. Classification rules look at the kind, not the display name,
 * so an admin can rename "Network" to "Wi-Fi &amp; VPN" without breaking any rule.
 */
public enum CategoryKind {
    HARDWARE,
    SOFTWARE,
    NETWORK,
    ACCOUNT_ACCESS,
    SECURITY,
    SYSTEM_OUTAGE,
    OTHER
}
