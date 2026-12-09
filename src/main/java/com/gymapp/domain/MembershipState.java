package com.gymapp.domain;

/**
 * The state of a membership on a given day. It is calculated, not stored.
 */
public enum MembershipState {
    PENDING,   // created but not paid yet
    UPCOMING,  // paid, starts in the future
    ACTIVE,
    FROZEN,
    EXPIRED
}
